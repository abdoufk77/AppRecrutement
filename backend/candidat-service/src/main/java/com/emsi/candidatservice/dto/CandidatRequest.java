package com.emsi.candidatservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création du profil candidat (le compte d'authentification est géré par Keycloak). */
public record CandidatRequest(
        @NotBlank @Size(max = 255) String keycloakId,
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 255) String email,
        @Size(max = 20) String telephone) {
}
