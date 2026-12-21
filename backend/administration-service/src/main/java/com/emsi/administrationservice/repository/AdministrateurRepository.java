package com.emsi.administrationservice.repository;

import com.emsi.administrationservice.entity.Administrateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdministrateurRepository extends JpaRepository<Administrateur, UUID> {

    Optional<Administrateur> findByKeycloakId(String keycloakId);

    Optional<Administrateur> findByEmail(String email);

    List<Administrateur> findByActif(boolean actif);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
