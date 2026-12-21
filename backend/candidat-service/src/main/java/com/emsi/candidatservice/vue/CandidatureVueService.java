package com.emsi.candidatservice.vue;

import com.emsi.candidatservice.dto.CandidatureDetailResponse;
import com.emsi.candidatservice.dto.HistoriqueStatutDto;
import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.entity.Candidature;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.exception.ResourceNotFoundException;
import com.emsi.candidatservice.feignclient.FichierDto;
import com.emsi.candidatservice.feignclient.ResilientFichiers;
import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.candidat.CandidatureConfirmeeEvent;
import com.emsi.contratevent.candidat.StatutModifieEvent;
import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.ia.AnalyseTermineeEvent;
import com.emsi.contratevent.offre.OffreValideeEvent;
import feign.FeignException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Côté commande (CQRS) : naissance de la vue dans la transaction du POST + projection des événements.
 * Côté requête : lecture de la vue seule (une ligne, zéro jointure, zéro appel offre-service).
 */
@Service
@Transactional(readOnly = true)
public class CandidatureVueService {

    private static final Logger log = LoggerFactory.getLogger(CandidatureVueService.class);

    private final CandidatureVueRepository repository;
    private final ResilientFichiers fichiers;

    public CandidatureVueService(CandidatureVueRepository repository, ResilientFichiers fichiers) {
        this.repository = repository;
        this.fichiers = fichiers;
    }

    // ------------------------------------------------------------------ côté commande : double écriture

    /** Appelée dans la transaction du POST : la vue existe dès l'écriture de la candidature (statut EN_ATTENTE_OFFRE). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void creerDepuis(Candidature candidature) {
        Candidat c = candidature.getCandidat();
        CandidatureVue vue = new CandidatureVue(candidature.getId(), c.getId(), candidature.getOffreId(),
                candidature.getDateCandidature(), candidature.getStatut());
        vue.completerCandidat(c.getNom(), c.getPrenom(), c.getEmail(), candidature.getCvId(), candidature.getMessage());
        vue.ajouterHistoriqueInitial("Candidature enregistrée, validation de l'offre en cours.");
        repository.save(vue);
    }

    // ------------------------------------------------------------------ côté commande : projections

    /** Le statut se déduit du TOPIC, pas d'un champ du message : validée = on complète l'offre, le statut ne bouge pas. */
    @Transactional
    public void surOffreValidee(OffreValideeEvent evenement) {
        CandidaturePayload p = evenement.candidature();
        CandidatureVue vue = obtenirOuCreer(p);
        vue.completerOffre(p.offreTitre(), p.offreEntreprise(), p.offreVille(), p.offreTypeContrat(),
                p.offreDateLimite(), p.recruteurId());
    }

    @Transactional
    public void surConfirmee(CandidatureConfirmeeEvent evenement) {
        CandidatureVue vue = obtenirOuCreer(evenement.candidature());
        vue.avancerStatut(StatutCandidature.SOUMISE, Instant.parse(evenement.occurredAt()),
                "Candidature confirmée : offre valide et analyse prise en charge.");
    }

    @Transactional
    public void surAnnulee(CandidatureAnnuleeEvent evenement) {
        CandidatureVue vue = obtenirOuCreer(evenement.candidature());
        vue.avancerStatut(StatutCandidature.ANNULEE, Instant.parse(evenement.occurredAt()),
                evenement.motif() != null ? evenement.motif() : "Candidature annulée.");
    }

    /** Ce topic porte plusieurs statuts (décision du recruteur) : seul cas où le statut vient du message. */
    @Transactional
    public void surStatutModifie(StatutModifieEvent evenement) {
        CandidatureVue vue = obtenirOuCreer(evenement.candidature());
        vue.avancerStatut(StatutCandidature.valueOf(evenement.nouveauStatut()),
                Instant.parse(evenement.occurredAt()), evenement.note());
    }

    @Transactional
    public void surAnalyseTerminee(AnalyseTermineeEvent evenement) {
        CandidatureVue vue = obtenirOuCreer(evenement.candidature());
        vue.definirScore(evenement.score());
    }

    /** Upsert : un événement peut précéder (ou suivre) les autres, la vue se crée au premier message reçu. */
    private CandidatureVue obtenirOuCreer(CandidaturePayload p) {
        return repository.verrouiller(p.id()).orElseGet(() -> {
            Instant date = p.dateCandidature() != null ? Instant.parse(p.dateCandidature()) : Instant.now();
            CandidatureVue vue = new CandidatureVue(p.id(), p.candidatId(), p.offreId(), date,
                    StatutCandidature.EN_ATTENTE_OFFRE);
            vue.completerCandidat(p.candidatNom(), p.candidatPrenom(), p.candidatEmail(), p.cvId(), p.message());
            vue.ajouterHistoriqueInitial("Candidature enregistrée, validation de l'offre en cours.");
            return repository.save(vue);
        });
    }

    // ------------------------------------------------------------------ côté requête

    /** Consultation enrichie (appel Feign vers stockage-service) : débit limité, repli sans enrichissement. */
    @RateLimiter(name = "consultation", fallbackMethod = "detailLimite")
    public CandidatureDetailResponse detail(UUID id) {
        CandidatureVue vue = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
        FichierDto cv = lireCvTolerant(vue.getCvId());
        return versReponse(vue, cv);
    }

    /** Quota atteint : données locales seules, sans appel Feign (mode dégradé). */
    public CandidatureDetailResponse detailLimite(UUID id, RequestNotPermitted cause) {
        CandidatureVue vue = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
        return versReponse(vue, null);
    }

    public List<UUID> idsDuRecruteur(UUID recruteurId) {
        return repository.idsDuRecruteur(recruteurId);
    }

    public Page<CandidatureDetailResponse> lister(UUID candidatId, UUID offreId, StatutCandidature statut,
                                                  UUID recruteurId, Pageable pageable) {
        Specification<CandidatureVue> filtres = (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (recruteurId != null) {
                predicats.add(cb.equal(root.get("recruteurId"), recruteurId));
            }
            if (candidatId != null) {
                predicats.add(cb.equal(root.get("candidatId"), candidatId));
            }
            if (offreId != null) {
                predicats.add(cb.equal(root.get("offreId"), offreId));
            }
            if (statut != null) {
                predicats.add(cb.equal(root.get("statut"), statut));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
        return repository.findAll(filtres, pageable).map(v -> versReponse(v, null));
    }

    /** Lecture tolérante : si stockage-service est indisponible, la candidature s'affiche sans nom de fichier. */
    private FichierDto lireCvTolerant(UUID cvId) {
        if (cvId == null) {
            return null;
        }
        try {
            return fichiers.getFichierByIdTolerant(cvId);
        } catch (FeignException e) {
            log.warn("Informations du CV {} indisponibles (stockage-service) : {}", cvId, e.getMessage());
            return null;
        }
    }

    private CandidatureDetailResponse versReponse(CandidatureVue v, FichierDto cv) {
        LocalDate dateLimite = v.getOffreDateLimite() != null ? LocalDate.parse(v.getOffreDateLimite()) : null;
        return new CandidatureDetailResponse(
                v.getId(), v.getCandidatId(), v.getCandidatNom(), v.getCandidatPrenom(), v.getCandidatEmail(),
                v.getMessage(), v.getDateCandidature(), v.getStatut().name(),
                v.getHistorique().stream().map(HistoriqueStatutDto::from).toList(),
                v.getOffreId(), v.getOffreTitre(), v.getOffreEntreprise(), v.getOffreVille(),
                v.getOffreTypeContrat(), dateLimite,
                v.getCvId(), cv != null ? cv.nomFichier() : null, cv != null ? cv.url() : null,
                v.getAnalyseScore());
    }
}
