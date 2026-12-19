package com.emsi.candidatservice.repository;

import com.emsi.candidatservice.entity.Candidat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidatRepository extends JpaRepository<Candidat, UUID> {

    Optional<Candidat> findByKeycloakId(String keycloakId);

    List<Candidat> findByActif(boolean actif);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
