package com.emsi.candidatservice.dto;

import com.emsi.candidatservice.entity.ExperienceProfessionnelle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ExperienceDto(
        @NotBlank @Size(max = 200) String poste,
        @Size(max = 200) String entreprise,
        @Size(max = 50) String periode,
        String description) {

    public static ExperienceDto from(ExperienceProfessionnelle e) {
        return new ExperienceDto(e.poste(), e.entreprise(), e.periode(), e.description());
    }

    public ExperienceProfessionnelle toEntity() {
        return new ExperienceProfessionnelle(poste.trim(), entreprise, periode, description);
    }
}
