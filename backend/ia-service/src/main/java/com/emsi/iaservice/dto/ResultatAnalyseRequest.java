package com.emsi.iaservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Résultat produit par le moteur d'analyse. Le score est compris entre 0 et 100. */
public record ResultatAnalyseRequest(
        @NotNull List<@NotBlank @Size(max = 255) String> competences,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double score,
        @NotBlank String justification) {
}
