package com.emsi.candidatservice.feignclient;

import java.util.UUID;

/** Copie partielle de RecruteurResponse (recruteur-service). */
public record RecruteurDto(UUID id, String keycloakId) {
}
