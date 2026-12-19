package com.emsi.contratevent.offre;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** L'offre est introuvable, non publiée ou expirée. */
public record OffreRefuseeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature,
        String motif) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static OffreRefuseeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature, String motif) {
        return new OffreRefuseeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature, motif);
    }
}
