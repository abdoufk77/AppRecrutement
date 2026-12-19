package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.entity.HistoriqueStatut;
import com.emsi.candidatservice.enums.StatutCandidature;

import java.time.Instant;

public record HistoriqueStatutDto(StatutCandidature statut, Instant date, String note) {

    public static HistoriqueStatutDto from(HistoriqueStatut h) {
        return new HistoriqueStatutDto(h.statut(), h.date(), h.note());
    }
}
