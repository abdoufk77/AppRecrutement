package com.emsi.offreservice.dto;

import com.emsi.offreservice.entity.Evenement;
import com.emsi.offreservice.enums.TypeEvenement;

import java.time.LocalDateTime;
import java.util.UUID;

public record EvenementResponse(
        UUID id,
        String titre,
        String organisateur,
        TypeEvenement type,
        LocalDateTime dateEvenement,
        String lieu,
        boolean enLigne,
        String description) {

    public static EvenementResponse from(Evenement e) {
        return new EvenementResponse(e.getId(), e.getTitre(), e.getOrganisateur(), e.getType(),
                e.getDateEvenement(), e.getLieu(), e.isEnLigne(), e.getDescription());
    }
}
