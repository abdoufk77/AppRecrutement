package com.emsi.iaservice.feignclient;

import java.util.UUID;

/** Copie partielle de CandidatureResponse (candidat-service). */
public record CandidatureDto(
        UUID id,
        UUID candidatId,
        UUID offreId,
        UUID cvId,
        String statut) {
}
