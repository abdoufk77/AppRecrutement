package com.emsi.stockageservice.dto;

import com.emsi.stockageservice.entity.Fichier;
import com.emsi.stockageservice.enums.TypeFichier;

import java.time.Instant;
import java.util.UUID;

/** Le champ url pointe vers le téléchargement via ce service (jamais vers le stockage objet directement). */
public record FichierResponse(
        UUID id,
        String nomFichier,
        TypeFichier type,
        String contentType,
        long taille,
        Instant dateUpload,
        String url) {

    public static FichierResponse from(Fichier f) {
        return new FichierResponse(f.getId(), f.getNomFichier(), f.getType(), f.getContentType(),
                f.getTaille(), f.getDateUpload(), "/api/fichiers/" + f.getId() + "/contenu");
    }
}
