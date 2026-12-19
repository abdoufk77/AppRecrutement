package com.emsi.candidatservice.service;

import com.emsi.candidatservice.dto.CandidatureRequest;
import com.emsi.candidatservice.dto.CandidatureResponse;
import com.emsi.candidatservice.dto.ChangementStatutRequest;
import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.entity.Candidature;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.exception.ConflictException;
import com.emsi.candidatservice.exception.ResourceNotFoundException;
import com.emsi.candidatservice.repository.CandidatRepository;
import com.emsi.candidatservice.repository.CandidatureRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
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

    public CandidatureService(CandidatureRepository repository, CandidatRepository candidatRepository) {
        this.repository = repository;
        this.candidatRepository = candidatRepository;
    }

    /**
     * Dépose une candidature au statut SOUMISE.
     * L'existence de l'offre n'est pas encore vérifiée auprès d'offre-service (appel inter-services à ajouter).
     */
    @Transactional
    public CandidatureResponse postuler(CandidatureRequest request) {
        Candidat candidat = candidatRepository.findById(request.candidatId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable : " + request.candidatId()));
        if (!candidat.isActif()) {
            throw new ConflictException("Ce compte candidat est désactivé");
        }
        if (repository.existsByCandidatIdAndOffreId(candidat.getId(), request.offreId())) {
            throw new ConflictException("Vous avez déjà postulé à cette offre");
        }
        UUID cvId = request.cvId() != null ? request.cvId() : candidat.getCvId();
        Candidature candidature = new Candidature(candidat, request.offreId(), cvId, request.message());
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

    private Candidature chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }
}
