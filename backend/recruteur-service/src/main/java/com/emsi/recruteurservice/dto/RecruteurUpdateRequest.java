package com.emsi.recruteurservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Modification d'un recruteur : le keycloakId n'est pas modifiable. */
public record RecruteurUpdateRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 255) String email,
        @Size(max = 20) String telephone,
        @Size(max = 150) String entreprise) {
}
