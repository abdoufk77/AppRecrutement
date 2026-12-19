package com.emsi.candidatservice.entity;

import com.emsi.candidatservice.enums.StatutCandidature;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

/** Une ligne de l'historique d'une candidature (changement de statut daté, avec note éventuelle). */
@Embeddable
public record HistoriqueStatut(
        @Enumerated(EnumType.STRING) @Column(name = "statut", nullable = false, length = 20) StatutCandidature statut,
        @Column(name = "date_changement", nullable = false) Instant date,
        @Column(name = "note", columnDefinition = "TEXT") String note) {
}
