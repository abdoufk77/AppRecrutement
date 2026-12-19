package com.emsi.offreservice.dto;

import com.emsi.offreservice.enums.TypeEvenement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record EvenementRequest(
        @NotBlank @Size(max = 200) String titre,
        @NotBlank @Size(max = 150) String organisateur,
        @NotNull TypeEvenement type,
        @NotNull LocalDateTime dateEvenement,
        @NotBlank @Size(max = 200) String lieu,
        boolean enLigne,
        String description) {
}
