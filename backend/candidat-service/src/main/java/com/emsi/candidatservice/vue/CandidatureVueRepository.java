package com.emsi.candidatservice.vue;

import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CandidatureVueRepository
        extends JpaRepository<CandidatureVue, UUID>, JpaSpecificationExecutor<CandidatureVue> {

    /** Lecture avec verrou : deux projections (topics différents, threads différents) ne s'écrasent pas. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from CandidatureVue v where v.id = :id")
    Optional<CandidatureVue> verrouiller(@Param("id") UUID id);

    @Query("select v.id from CandidatureVue v where v.recruteurId = :recruteurId")
    java.util.List<UUID> idsDuRecruteur(@Param("recruteurId") UUID recruteurId);
}
