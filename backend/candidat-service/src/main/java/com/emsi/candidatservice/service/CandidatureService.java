package com.emsi.candidatservice.service;

import com.emsi.candidatservice.dto.CandidatureDetailResponse;
import com.emsi.candidatservice.dto.CandidatureRequest;
import com.emsi.candidatservice.dto.CandidatureResponse;
import com.emsi.candidatservice.dto.ChangementStatutRequest;
import com.emsi.candidatservice.dto.HistoriqueStatutDto;
import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.entity.Candidature;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.exception.ConflictException;
import com.emsi.candidatservice.exception.RequeteInvalideException;
import com.emsi.candidatservice.exception.ResourceNotFoundException;
import com.emsi.candidatservice.feignclient.FichierDto;
import com.emsi.candidatservice.feignclient.FichierRequest;
import com.emsi.candidatservice.feignclient.OffreDto;
import com.emsi.candidatservice.feignclient.OffreRequest;
import com.emsi.candidatservice.repository.CandidatRepository;
import com.emsi.candidatservice.repository.CandidatureRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CandidatureService {

    private final CandidatureRepository repository;
    private final CandidatRepository candidatRepository;
    private final OffreRequest offreRequest;
    private final FichierRequest fichierRequest;

    public CandidatureService(CandidatureRepository repository, CandidatRepository candidatRepository,
                              OffreRequest offreRequest, FichierRequest fichierRequest) {
        this.repository = repository;
        this.candidatRepository = candidatRepository;
        this.offreRequest = offreRequest;
        this.fichierRequest = fichierRequest;
    }

    /**
     * Dépose une candidature au statut SOUMISE.
     * Ordre des contrôles : clé d'idempotence (avant tout appel distant), candidat local,
     * offre via OpenFeign (publiée et non expirée), CV via OpenFeign (fichier de type CV).
     * Aucune exception Feign n'est capturée ici : elles remontent à GlobalExceptionHandler.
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

        // 3. Offre (offre-service) : décision immédiate
        OffreDto offre = offreRequest.getOffreById(request.offreId());
        if (!"PUBLIEE".equals(offre.statut())) {
            throw new RequeteInvalideException("Cette offre n'est pas ouverte aux candidatures");
        }
        if (offre.dateLimite() != null && offre.dateLimite().isBefore(LocalDate.now())) {
            throw new RequeteInvalideException("La date limite de candidature est dépassée");
        }

        // 4. CV (stockage-service) : celui de la requête, sinon celui du profil
        UUID cvId = request.cvId() != null ? request.cvId() : candidat.getCvId();
        if (cvId != null) {
            verifierCv(cvId);
        }

        Candidature candidature = new Candidature(candidat, offre.id(), cvId, request.message(), idempotencyKey);
        return CandidatureResponse.from(repository.save(candidature));
    }

    public List<CandidatureResponse> lister(UUID candidatId, UUID offreId, StatutCandidature statut) {
        Specification<Candidature> filtres = (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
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
        return repository.findAll(filtres, Sort.by(Sort.Direction.DESC, "dateCandidature"))
                .stream().map(CandidatureResponse::from).toList();
    }

    public CandidatureResponse trouver(UUID id) {
        return CandidatureResponse.from(chercher(id));
    }

    /**
     * Consultation enrichie : la candidature est chargée localement, puis complétée avec
     * l'offre (offre-service) et le CV (stockage-service) récupérés par OpenFeign.
     */
    public CandidatureDetailResponse trouverDetail(UUID id) {
        Candidature c = chercher(id);
        Candidat candidat = c.getCandidat();
        OffreDto offre = offreRequest.getOffreById(c.getOffreId());
        FichierDto cv = c.getCvId() != null ? fichierRequest.getFichierById(c.getCvId()) : null;
        return new CandidatureDetailResponse(
                c.getId(), candidat.getId(), candidat.getNom(), candidat.getPrenom(), candidat.getEmail(),
                c.getMessage(), c.getDateCandidature(), c.getStatut().name(),
                c.getHistorique().stream().map(HistoriqueStatutDto::from).toList(),
                offre.id(), offre.titre(), offre.entreprise(), offre.ville(), offre.typeContrat(),
                offre.dateLimite(),
                c.getCvId(), cv != null ? cv.nomFichier() : null, cv != null ? cv.url() : null);
    }

    /**
     * Règles : ACCEPTEE et REFUSEE sont finaux ; on ne revient jamais à SOUMISE ;
     * le nouveau statut doit différer de l'actuel.
     */
    @Transactional
    public CandidatureResponse changerStatut(UUID id, ChangementStatutRequest request) {
        Candidature candidature = chercher(id);
        StatutCandidature actuel = candidature.getStatut();
        StatutCandidature nouveau = request.statut();
        if (actuel.estFinal()) {
            throw new ConflictException("La candidature est déjà clôturée (" + actuel + ")");
        }
        if (nouveau == actuel) {
            throw new ConflictException("La candidature est déjà au statut " + actuel);
        }
        if (nouveau == StatutCandidature.SOUMISE) {
            throw new ConflictException("Impossible de revenir au statut SOUMISE");
        }
        candidature.changerStatut(nouveau, request.note());
        return CandidatureResponse.from(candidature);
    }

    /** Le candidat retire sa candidature tant qu'elle n'est pas clôturée. */
    @Transactional
    public void retirer(UUID id) {
        Candidature candidature = chercher(id);
        if (candidature.getStatut().estFinal()) {
            throw new ConflictException("Une candidature clôturée ne peut plus être retirée");
        }
        repository.delete(candidature);
    }

    private void verifierCv(UUID cvId) {
        FichierDto fichier = fichierRequest.getFichierById(cvId);
        if (!"CV".equals(fichier.type())) {
            throw new RequeteInvalideException("Le fichier joint n'est pas un CV");
        }
    }

    private Candidature chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }
}
