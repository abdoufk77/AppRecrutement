package com.emsi.offreservice.dto;

import com.emsi.offreservice.entity.ExigenceOffre;
import com.emsi.offreservice.enums.TypeExigence;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Une compétence demandée ou une mission de l'offre (utilisé en entrée et en sortie). */
public record ExigenceDto(
        @NotNull TypeExigence type,
        @NotBlank @Size(max = 255) String libelle) {

    public static ExigenceDto from(ExigenceOffre e) {
        return new ExigenceDto(e.getType(), e.getLibelle());
    }
}
