package com.emsi.offreservice.feignclient;

import java.util.UUID;

/** Copie partielle de RecruteurResponse (recruteur-service). */
public record RecruteurDto(
        UUID id,
        String nom,
        String prenom,
        String email,
        boolean actif) {
}
