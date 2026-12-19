package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.entity.Formation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FormationDto(
        @NotBlank @Size(max = 200) String titre,
        @Size(max = 50) String periode,
        @Size(max = 200) String lieu) {

    public static FormationDto from(Formation f) {
        return new FormationDto(f.titre(), f.periode(), f.lieu());
    }

    public Formation toEntity() {
        return new Formation(titre.trim(), periode, lieu);
    }
}
