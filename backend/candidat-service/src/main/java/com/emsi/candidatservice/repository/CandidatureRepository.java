package com.emsi.candidatservice.repository;

import com.emsi.candidatservice.entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID>, JpaSpecificationExecutor<Candidature> {

    Optional<Candidature> findCandidatureByIdempotencyKey(String idempotencyKey);

    boolean existsByCandidatIdAndOffreId(UUID candidatId, UUID offreId);

    boolean existsByCandidatId(UUID candidatId);
}
