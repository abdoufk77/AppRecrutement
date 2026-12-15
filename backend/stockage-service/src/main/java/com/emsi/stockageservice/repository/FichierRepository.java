package com.emsi.stockageservice.repository;

import com.emsi.stockageservice.entity.Fichier;
import com.emsi.stockageservice.enums.TypeFichier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FichierRepository extends JpaRepository<Fichier, UUID> {

    List<Fichier> findAllByOrderByDateUploadDesc();

    List<Fichier> findByTypeOrderByDateUploadDesc(TypeFichier type);
}
