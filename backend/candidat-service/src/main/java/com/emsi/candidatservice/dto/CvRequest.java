package com.emsi.candidatservice.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Associe au candidat un CV déjà déposé dans stockage-service. */
public record CvRequest(@NotNull UUID cvId) {
}
