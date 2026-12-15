package com.emsi.recruteurservice.dto;

import com.emsi.recruteurservice.entity.Recruteur;

import java.util.UUID;

public record RecruteurResponse(
        UUID id,
        String keycloakId,
        String nom,
        String prenom,
        String email,
        String telephone,
        boolean actif) {

    public static RecruteurResponse from(Recruteur r) {
        return new RecruteurResponse(r.getId(), r.getKeycloakId(), r.getNom(), r.getPrenom(),
                r.getEmail(), r.getTelephone(), r.isActif());
    }
}
