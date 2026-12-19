package com.emsi.candidatservice.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Candidature enrichie lue depuis la VUE CQRS (candidature_vue) : plus aucun appel à offre-service.
 * Seules les informations du fichier CV (stockage-service) restent lues à la demande par OpenFeign, de façon tolérante.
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
        String cvUrl,
        Double analyseScore) {
}
