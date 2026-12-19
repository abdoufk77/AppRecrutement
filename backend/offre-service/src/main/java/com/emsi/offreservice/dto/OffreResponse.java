package com.emsi.offreservice.dto;

import com.emsi.offreservice.entity.Offre;
import com.emsi.offreservice.enums.StatutOffre;
import com.emsi.offreservice.enums.TypeContrat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OffreResponse(
        UUID id,
        UUID recruteurId,
        String titre,
        String entreprise,
        String ville,
        TypeContrat typeContrat,
        String domaine,
        String duree,
        String niveauEtude,
        String description,
        LocalDate datePublication,
        LocalDate dateLimite,
        StatutOffre statut,
        List<ExigenceDto> exigences) {

    public static OffreResponse from(Offre o) {
        return new OffreResponse(o.getId(), o.getRecruteurId(), o.getTitre(), o.getEntreprise(), o.getVille(),
                o.getTypeContrat(), o.getDomaine(), o.getDuree(), o.getNiveauEtude(), o.getDescription(),
                o.getDatePublication(), o.getDateLimite(), o.getStatut(),
                o.getExigences().stream().map(ExigenceDto::from).toList());
    }
}
