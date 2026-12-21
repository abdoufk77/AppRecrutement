package com.emsi.offreservice.repository;

import com.emsi.offreservice.entity.InscriptionEvenement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface InscriptionEvenementRepository extends JpaRepository<InscriptionEvenement, UUID> {

    List<InscriptionEvenement> findByUtilisateurId(String utilisateurId);

    boolean existsByEvenementIdAndUtilisateurId(UUID evenementId, String utilisateurId);

    @Transactional
    void deleteByEvenementIdAndUtilisateurId(UUID evenementId, String utilisateurId);

    @Transactional
    void deleteByEvenementId(UUID evenementId);
}
