package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.entity.Candidat;

import java.util.List;
import java.util.UUID;

public record CandidatResponse(
        UUID id,
        String keycloakId,
        String nom,
        String prenom,
        String email,
        String telephone,
        String titre,
        String ville,
        String disponibilite,
        String lienProfil,
        UUID cvId,
        boolean notifStatuts,
        boolean notifRecommandations,
        boolean actif,
        List<String> competences,
        List<FormationDto> formations,
        List<ExperienceDto> experiences,
        List<ProjetDto> projets,
        java.time.Instant dateInscription) {

    public static CandidatResponse from(Candidat c) {
        return new CandidatResponse(c.getId(), c.getKeycloakId(), c.getNom(), c.getPrenom(), c.getEmail(),
                c.getTelephone(), c.getTitre(), c.getVille(), c.getDisponibilite(), c.getLienProfil(),
                c.getCvId(), c.isNotifStatuts(), c.isNotifRecommandations(), c.isActif(),
                List.copyOf(c.getCompetences()),
                c.getFormations().stream().map(FormationDto::from).toList(),
                c.getExperiences().stream().map(ExperienceDto::from).toList(),
                c.getProjets().stream().map(ProjetDto::from).toList(),
                c.getDateInscription());
    }
}
