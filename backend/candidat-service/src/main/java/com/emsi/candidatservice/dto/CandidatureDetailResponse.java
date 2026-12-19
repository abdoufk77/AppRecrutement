package com.emsi.candidatservice.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Candidature enrichie : données locales + informations de l'offre (offre-service)
 * et du CV (stockage-service) récupérées par OpenFeign.
 */
public record CandidatureDetailResponse(
        UUID id,
        UUID candidatId,
        String candidatNom,
        String candidatPrenom,
        String candidatEmail,
        String message,
        Instant dateCandidature,
        String statut,
        List<HistoriqueStatutDto> historique,
        UUID offreId,
        String offreTitre,
        String offreEntreprise,
        String offreVille,
        String offreTypeContrat,
        LocalDate offreDateLimite,
        UUID cvId,
        String cvNomFichier,
        String cvUrl) {
}
