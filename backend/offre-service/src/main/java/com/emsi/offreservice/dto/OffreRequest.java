package com.emsi.offreservice.dto;

import com.emsi.offreservice.enums.TypeContrat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Création d'une offre (elle est créée en BROUILLON ; la publication est une action séparée). */
public record OffreRequest(
        @NotNull UUID recruteurId,
        @NotBlank @Size(max = 200) String titre,
        @NotBlank @Size(max = 150) String entreprise,
        @NotBlank @Size(max = 100) String ville,
        @NotNull TypeContrat typeContrat,
        @NotBlank @Size(max = 100) String domaine,
        @Size(max = 50) String duree,
        @Size(max = 100) String niveauEtude,
        String description,
        LocalDate dateLimite,
        @Valid List<ExigenceDto> exigences) {
}
