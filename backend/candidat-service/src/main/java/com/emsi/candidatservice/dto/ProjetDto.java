package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.entity.Projet;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjetDto(
        @NotBlank @Size(max = 200) String titre,
        String description) {

    public static ProjetDto from(Projet p) {
        return new ProjetDto(p.titre(), p.description());
    }

    public Projet toEntity() {
        return new Projet(titre.trim(), description);
    }
}
