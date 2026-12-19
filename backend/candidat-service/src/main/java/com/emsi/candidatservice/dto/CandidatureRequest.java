package com.emsi.candidatservice.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CandidatureRequest(
        @NotNull UUID candidatId,
        @NotNull UUID offreId,
        UUID cvId,
        String message) {
}
