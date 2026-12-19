package com.emsi.contratevent.offre;

import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** L'offre est archivée : candidat-service annule les candidatures encore en cours (compensation). */
public record OffreArchiveeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        UUID offreId,
        String titre,
        String entreprise,
        UUID recruteurId) implements EnvelopeEvenement {

    public static OffreArchiveeEvent creer(String correlationId, UUID causationId, UUID offreId,
                                           String titre, String entreprise, UUID recruteurId) {
        return new OffreArchiveeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, offreId, titre, entreprise, recruteurId);
    }
}
