package com.emsi.candidatservice.feignclient;

import java.util.UUID;

/** Copie partielle de FichierResponse (stockage-service). */
public record FichierDto(
        UUID id,
        String nomFichier,
        String type,
        String contentType,
        long taille,
        String url) {
}
