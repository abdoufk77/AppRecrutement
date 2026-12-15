package com.emsi.iaservice.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Demande d'analyse du CV d'une candidature. */
public record AnalyseRequest(
        @NotNull UUID candidatureId,
        @NotNull UUID cvId) {
}
