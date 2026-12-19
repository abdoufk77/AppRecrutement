package com.emsi.notificationservice.dto;

import com.emsi.notificationservice.enums.TypeNotification;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Création d'une notification (appelée par les autres services). */
public record NotificationRequest(
        @NotBlank @Size(max = 255) String destinataireId,
        @NotNull TypeNotification type,
        @NotBlank @Size(max = 200) String titre,
        @NotBlank String texte) {
}
