package com.emsi.iaservice.repository;

import com.emsi.iaservice.entity.AnalyseCv;
import com.emsi.iaservice.enums.StatutAnalyse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AnalyseCvRepository extends JpaRepository<AnalyseCv, UUID> {

    List<AnalyseCv> findByCandidatureId(UUID candidatureId);

    List<AnalyseCv> findByStatut(StatutAnalyse statut);

    List<AnalyseCv> findByCandidatureIdAndStatut(UUID candidatureId, StatutAnalyse statut);

    /** Vrai s'il existe déjà une analyse (hors échec) pour ce couple candidature / CV. */
    boolean existsByCandidatureIdAndCvIdAndStatutNot(UUID candidatureId, UUID cvId, StatutAnalyse statut);

    /** Vrai s'il existe déjà une analyse de cette candidature dans l'un de ces statuts. */
    boolean existsByCandidatureIdAndStatutIn(UUID candidatureId, Collection<StatutAnalyse> statuts);

    /** Compensation : transition conditionnelle (0 ligne = rien à libérer ou déjà libéré). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update AnalyseCv a set a.statut = :vers where a.candidatureId = :candidatureId and a.statut in :depuis")
    int changerStatutSi(@Param("candidatureId") UUID candidatureId, @Param("vers") StatutAnalyse vers,
                        @Param("depuis") Collection<StatutAnalyse> depuis);
}
