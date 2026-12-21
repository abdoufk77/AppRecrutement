package com.emsi.administrationservice.dto;

import com.emsi.administrationservice.entity.Administrateur;

import java.util.UUID;

public record AdministrateurResponse(
        UUID id,
        String keycloakId,
        String nom,
        String prenom,
        String email,
        String telephone,
        boolean actif,
        java.time.Instant dateInscription) {

    public static AdministrateurResponse from(Administrateur r) {
        return new AdministrateurResponse(r.getId(), r.getKeycloakId(), r.getNom(), r.getPrenom(),
                r.getEmail(), r.getTelephone(), r.isActif(), r.getDateInscription());
    }
}
