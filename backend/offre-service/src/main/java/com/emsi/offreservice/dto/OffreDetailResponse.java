package com.emsi.offreservice.dto;

/** Offre locale enrichie avec le recruteur responsable (recruteur-service, via OpenFeign). */
public record OffreDetailResponse(
        OffreResponse offre,
        String recruteurNom,
        String recruteurPrenom,
        String recruteurEmail) {
}
