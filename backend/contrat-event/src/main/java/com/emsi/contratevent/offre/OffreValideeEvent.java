package com.emsi.contratevent.offre;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** L'offre est publiée et ouverte : le payload est enrichi des champs offre* et recruteurId. */
public record OffreValideeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static OffreValideeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature) {
        return new OffreValideeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature);
    }
}
