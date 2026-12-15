package com.emsi.iaservice.repository;

import com.emsi.iaservice.entity.AnalyseCv;
import com.emsi.iaservice.enums.StatutAnalyse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AnalyseCvRepository extends JpaRepository<AnalyseCv, UUID> {

    List<AnalyseCv> findByCandidatureId(UUID candidatureId);

    List<AnalyseCv> findByStatut(StatutAnalyse statut);

    List<AnalyseCv> findByCandidatureIdAndStatut(UUID candidatureId, StatutAnalyse statut);

    /** Vrai s'il existe déjà une analyse (hors échec) pour ce couple candidature / CV. */
    boolean existsByCandidatureIdAndCvIdAndStatutNot(UUID candidatureId, UUID cvId, StatutAnalyse statut);
}
