package com.emsi.stockageservice.repository;

import com.emsi.stockageservice.entity.Fichier;
import com.emsi.stockageservice.enums.TypeFichier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FichierRepository extends JpaRepository<Fichier, UUID> {

    List<Fichier> findAllByOrderByDateUploadDesc();

    List<Fichier> findByTypeOrderByDateUploadDesc(TypeFichier type);

    Page<Fichier> findByType(TypeFichier type, Pageable pageable);

    Page<Fichier> findByProprietaire(String proprietaire, Pageable pageable);

    Page<Fichier> findByProprietaireAndType(String proprietaire, TypeFichier type, Pageable pageable);

    List<Fichier> findByProprietaireAndType(String proprietaire, TypeFichier type);

    Optional<Fichier> findFirstByProprietaireAndTypeOrderByDateUploadDesc(String proprietaire, TypeFichier type);
}
