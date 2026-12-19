package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.enums.StatutCandidature;
import jakarta.validation.constraints.NotNull;

public record ChangementStatutRequest(
        @NotNull StatutCandidature statut,
        String note) {
}
