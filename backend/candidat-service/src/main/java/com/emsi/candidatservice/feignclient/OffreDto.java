package com.emsi.candidatservice.feignclient;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Copie partielle de OffreResponse (offre-service) : seuls les champs utiles ici sont déclarés.
 * statut et typeContrat restent des String pour ne pas dépendre des énumérations de l'autre service.
 */
public record OffreDto(
        UUID id,
        UUID recruteurId,
        String titre,
        String entreprise,
        String ville,
        String typeContrat,
        String domaine,
        LocalDate dateLimite,
        String statut) {
}
