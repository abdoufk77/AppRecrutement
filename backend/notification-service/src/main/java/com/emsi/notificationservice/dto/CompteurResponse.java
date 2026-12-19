package com.emsi.notificationservice.dto;

/** Nombre de notifications non lues d'un destinataire (pastille de la cloche). */
public record CompteurResponse(String destinataireId, long nonLues) {
}
