package com.emsi.recruteurservice.repository;

import com.emsi.recruteurservice.entity.Recruteur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecruteurRepository extends JpaRepository<Recruteur, UUID> {

    Optional<Recruteur> findByKeycloakId(String keycloakId);

    Optional<Recruteur> findByEmail(String email);

    List<Recruteur> findByActif(boolean actif);

    org.springframework.data.domain.Page<Recruteur> findByActif(boolean actif, org.springframework.data.domain.Pageable pageable);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
