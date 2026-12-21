package com.emsi.candidatservice.service;

import com.emsi.candidatservice.dto.CandidatureRequest;
import com.emsi.candidatservice.dto.CandidatureResponse;
import com.emsi.candidatservice.dto.ChangementStatutRequest;
import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.entity.Candidature;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.exception.ConflictException;
import com.emsi.candidatservice.exception.RequeteInvalideException;
import com.emsi.candidatservice.exception.ResourceNotFoundException;
import com.emsi.candidatservice.feignclient.FichierDto;
import com.emsi.candidatservice.feignclient.ResilientFichiers;
import com.emsi.candidatservice.repository.CandidatRepository;
import com.emsi.candidatservice.outbox.OutboxService;
import com.emsi.candidatservice.repository.CandidatureRepository;
import com.emsi.candidatservice.saga.CandidatureSagaService;
import com.emsi.candidatservice.vue.CandidatureVueService;
import com.emsi.contratevent.candidat.CandidatureCreeeEvent;
import com.emsi.contratevent.commun.Topics;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CandidatureService {

    private final CandidatureRepository repository;
    private final CandidatRepository candidatRepository;
    private final ResilientFichiers fichiers;
    private final OutboxService outbox;
    private final CandidatureVueService vueService;
    private final CandidatureSagaService saga;

    public CandidatureService(CandidatureRepository repository, CandidatRepository candidatRepository,
                              ResilientFichiers fichiers, OutboxService outbox,
                              CandidatureVueService vueService, CandidatureSagaService saga) {
        this.repository = repository;
        this.candidatRepository = candidatRepository;
        this.fichiers = fichiers;
        this.outbox = outbox;
        this.vueService = vueService;
        this.saga = saga;
    }

    /**
     * Dépose une candidature (point d'entrée de la saga chorégraphiée). Ce POST ne valide PLUS l'offre en
     * synchrone : il enregistre la candidature au statut EN_ATTENTE_OFFRE, crée la vue de lecture (double écriture)
     * et écrit candidature.creee dans l'outbox, le tout dans UNE transaction. offre-service valide ensuite l'offre
     * de son côté ; le contrôleur répond 202 sans attendre la fin de la saga.
     * Contrôles conservés en synchrone : clé d'idempotence, candidat local, doublon, CV (décision immédiate, OpenFeign).
     */
    @Transactional
    public CandidatureResponse postuler(CandidatureRequest request, String idempotencyKey) {
        // 1. Idempotence : rejeter une opération déjà traitée, sans appel externe
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
            throw new RequeteInvalideException("Clé d'idempotence invalide");
        }
        if (repository.findCandidatureByIdempotencyKey(idempotencyKey).isPresent()) {
            throw new RequeteInvalideException("Opération déjà traitée");
        }

        // 2. Candidat (base locale)
        Candidat candidat = candidatRepository.findById(request.candidatId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable : " + request.candidatId()));
        if (!candidat.isActif()) {
            throw new RequeteInvalideException("Ce compte candidat est désactivé");
        }
        if (repository.existsByCandidatIdAndOffreId(candidat.getId(), request.offreId())) {
            throw new ConflictException("Vous avez déjà postulé à cette offre");
        }

        // 3. CV (stockage-service) : celui de la requête, sinon celui du profil
        UUID cvId = request.cvId() != null ? request.cvId() : candidat.getCvId();
        if (cvId != null) {
            verifierCv(cvId);
        }

        // 4. Écriture : candidature (EN_ATTENTE_OFFRE) + vue + outbox, dans la même transaction
        Candidature candidature = repository.save(
                new Candidature(candidat, request.offreId(), cvId, request.message(), idempotencyKey));
        vueService.creerDepuis(candidature);
        outbox.ecrire(Topics.CANDIDATURE_CREEE, candidature.getId().toString(),
                CandidatureCreeeEvent.creer(idempotencyKey, null, saga.payloadDepuis(candidature)));
        return CandidatureResponse.from(candidature);
    }

    public Page<CandidatureResponse> lister(UUID candidatId, UUID offreId, StatutCandidature statut,
                                            UUID recruteurId, Pageable pageable) {
        List<UUID> idsRecruteur = recruteurId == null ? null : vueService.idsDuRecruteur(recruteurId);
        Specification<Candidature> filtres = (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (idsRecruteur != null) {
                predicats.add(idsRecruteur.isEmpty() ? cb.disjunction() : root.get("id").in(idsRecruteur));
            }
            if (candidatId != null) {
                predicats.add(cb.equal(root.get("candidat").get("id"), candidatId));
            }
            if (offreId != null) {
                predicats.add(cb.equal(root.get("offreId"), offreId));
            }
            if (statut != null) {
                predicats.add(cb.equal(root.get("statut"), statut));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
        return repository.findAll(filtres, pageable).map(CandidatureResponse::from);
    }

    public CandidatureResponse trouver(UUID id) {
        return CandidatureResponse.from(chercher(id));
    }

    /**
     * Décision du recruteur. Règles : pas de changement tant que la saga n'est pas terminée (EN_ATTENTE_OFFRE) ;
     * ACCEPTEE, REFUSEE et ANNULEE sont finaux ; un statut ne recule jamais ; SOUMISE et ANNULEE sont réservés au
     * processus (saga / annulation). Publie candidature.statut.modifie via l'outbox.
     */
    @Transactional
    public CandidatureResponse changerStatut(UUID id, ChangementStatutRequest request) {
        Candidature candidature = chercher(id);
        StatutCandidature actuel = candidature.getStatut();
        StatutCandidature nouveau = request.statut();
        if (actuel == StatutCandidature.EN_ATTENTE_OFFRE) {
            throw new ConflictException("La candidature est encore en cours de validation");
        }
        if (actuel.estFinal()) {
            throw new ConflictException("La candidature est déjà clôturée (" + actuel + ")");
        }
        if (nouveau == actuel) {
            throw new ConflictException("La candidature est déjà au statut " + actuel);
        }
        if (nouveau == StatutCandidature.SOUMISE || nouveau == StatutCandidature.EN_ATTENTE_OFFRE) {
            throw new ConflictException("Le statut " + nouveau + " est géré par le processus de candidature");
        }
        if (nouveau == StatutCandidature.ANNULEE) {
            throw new ConflictException("Utilisez l'annulation de la candidature (POST /{id}/annulation)");
        }
        if (nouveau.rang() < actuel.rang()) {
            throw new ConflictException("Impossible de revenir de " + actuel + " à " + nouveau);
        }
        candidature.changerStatut(nouveau, request.note());
        saga.publierStatut(candidature, actuel.name(), nouveau.name(), request.note(),
                correlation(candidature), null);
        return CandidatureResponse.from(candidature);
    }

    /**
     * Le candidat retire sa candidature tant qu'elle n'est pas clôturée. La ligne est conservée (statut ANNULEE) et
     * candidature.annulee déclenche la compensation chez ia-service (annulation de l'analyse).
     */
    @Transactional
    public CandidatureResponse annuler(UUID id) {
        Candidature candidature = chercher(id);
        if (candidature.getStatut().estFinal()) {
            throw new ConflictException("Une candidature clôturée ne peut plus être retirée (" + candidature.getStatut() + ")");
        }
        StatutCandidature avant = candidature.getStatut();
        if (repository.changerStatutSi(id, StatutCandidature.ANNULEE, java.util.EnumSet.of(avant)) == 0) {
            throw new ConflictException("La candidature vient d'évoluer, réessayez");
        }
        Candidature rechargee = chercher(id);
        saga.annuler(id, saga.payloadDepuis(rechargee), null, correlation(rechargee), "Candidature retirée par le candidat.");
        return CandidatureResponse.from(rechargee);
    }

    private String correlation(Candidature c) {
        return c.getIdempotencyKey() != null ? c.getIdempotencyKey() : c.getId().toString();
    }

    private void verifierCv(UUID cvId) {
        FichierDto fichier = fichiers.getFichierByIdStrict(cvId);
        if (!"CV".equals(fichier.type())) {
            throw new RequeteInvalideException("Le fichier joint n'est pas un CV");
        }
    }

    private Candidature chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }
}
