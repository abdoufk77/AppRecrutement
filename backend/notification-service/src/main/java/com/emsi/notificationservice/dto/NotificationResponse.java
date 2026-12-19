package com.emsi.notificationservice.dto;

import com.emsi.notificationservice.entity.Notification;
import com.emsi.notificationservice.enums.TypeNotification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String destinataireId,
        TypeNotification type,
        String titre,
        String texte,
        Instant dateCreation,
        boolean lue) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getDestinataireId(), n.getType(), n.getTitre(),
                n.getTexte(), n.getDateCreation(), n.isLue());
    }
}
