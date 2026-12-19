package com.emsi.candidatservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Mise à jour complète du profil. Les listes remplacent celles qui existent ; une liste absente (null)
 * est traitée comme vide. Les préférences absentes (null) ne sont pas modifiées.
 */
public record ProfilCandidatRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 255) String email,
        @Size(max = 20) String telephone,
        @Size(max = 200) String titre,
        @Size(max = 100) String ville,
        @Size(max = 100) String disponibilite,
        @Size(max = 255) String lienProfil,
        List<@NotBlank @Size(max = 100) String> competences,
        @Valid List<FormationDto> formations,
        @Valid List<ExperienceDto> experiences,
        @Valid List<ProjetDto> projets,
        Boolean notifStatuts,
        Boolean notifRecommandations) {
}
