package com.emsi.iaservice.dto;

import com.emsi.iaservice.entity.AnalyseCv;
import com.emsi.iaservice.enums.StatutAnalyse;

import java.util.List;
import java.util.UUID;

public record AnalyseResponse(
        UUID id,
        UUID candidatureId,
        UUID cvId,
        List<String> competences,
        Double score,
        String justification,
        StatutAnalyse statut) {

    public static AnalyseResponse from(AnalyseCv a) {
        return new AnalyseResponse(a.getId(), a.getCandidatureId(), a.getCvId(),
                List.copyOf(a.getCompetences()), a.getScore(), a.getJustification(), a.getStatut());
    }
}
