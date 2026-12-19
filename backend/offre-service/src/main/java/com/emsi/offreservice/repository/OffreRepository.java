package com.emsi.offreservice.repository;

import com.emsi.offreservice.entity.Offre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

/** Les recherches filtrées passent par {@link JpaSpecificationExecutor} (critères facultatifs). */
public interface OffreRepository extends JpaRepository<Offre, UUID>, JpaSpecificationExecutor<Offre> {
}
