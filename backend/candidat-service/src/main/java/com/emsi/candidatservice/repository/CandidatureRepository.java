package com.emsi.candidatservice.repository;

import com.emsi.candidatservice.entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.emsi.candidatservice.enums.StatutCandidature;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID>, JpaSpecificationExecutor<Candidature> {

    Optional<Candidature> findCandidatureByIdempotencyKey(String idempotencyKey);

    boolean existsByCandidatIdAndOffreId(UUID candidatId, UUID offreId);

    boolean existsByCandidatId(UUID candidatId);

    /**
     * Transition conditionnelle : le statut ne change que s'il est encore dans « depuis ».
     * Retourne 0 si la candidature a déjà évolué (message rejoué ou arrivé trop tard) : on ignore alors l'événement.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Candidature c set c.statut = :vers where c.id = :id and c.statut in :depuis")
    int changerStatutSi(@Param("id") UUID id, @Param("vers") StatutCandidature vers,
                        @Param("depuis") Collection<StatutCandidature> depuis);

    List<Candidature> findByOffreIdAndStatutIn(UUID offreId, Collection<StatutCandidature> statuts);
}
