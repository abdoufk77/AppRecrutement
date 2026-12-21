package com.emsi.iaservice.feignclient;

import java.util.List;
import java.util.UUID;

public record OffreDto(
        UUID id,
        String titre,
        String entreprise,
        String ville,
        String typeContrat,
        String description,
        List<Exigence> exigences) {

    public record Exigence(String type, String libelle) {
    }
}
