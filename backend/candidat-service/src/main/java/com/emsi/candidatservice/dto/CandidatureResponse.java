package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.entity.Candidature;
import com.emsi.candidatservice.enums.StatutCandidature;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CandidatureResponse(
        UUID id,
        UUID candidatId,
        String candidatNom,
        String candidatPrenom,
        UUID offreId,
        UUID cvId,
        String message,
        Instant dateCandidature,
        StatutCandidature statut,
        List<HistoriqueStatutDto> historique) {

    public static CandidatureResponse from(Candidature c) {
        return new CandidatureResponse(c.getId(), c.getCandidat().getId(), c.getCandidat().getNom(),
                c.getCandidat().getPrenom(), c.getOffreId(), c.getCvId(), c.getMessage(),
                c.getDateCandidature(), c.getStatut(),
                c.getHistorique().stream().map(HistoriqueStatutDto::from).toList());
    }
}
