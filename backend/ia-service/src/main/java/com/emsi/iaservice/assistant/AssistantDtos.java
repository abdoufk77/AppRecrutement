package com.emsi.iaservice.assistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AssistantDtos {

    private AssistantDtos() {
    }

    public record Message(@NotBlank @Pattern(regexp = "user|model") String role,
                          @NotBlank @Size(max = 2000) String texte) {
    }

    /** contexte : résumé des données de l'utilisateur (profil, offres...) construit par le frontend. */
    public record AssistantRequest(@NotBlank @Size(max = 1000) String message,
                                   @Size(max = 12) List<@Valid Message> historique,
                                   @Size(max = 6000) String contexte,
                                   @Pattern(regexp = "candidat|recruteur") String espace) {
    }

    public record AssistantResponse(String reponse) {
    }
}
