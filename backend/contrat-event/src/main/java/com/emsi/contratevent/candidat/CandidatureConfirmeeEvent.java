package com.emsi.contratevent.candidat;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** Fait terminal du chemin nominal : l'offre est valide, la candidature est enregistrée (SOUMISE). */
public record CandidatureConfirmeeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static CandidatureConfirmeeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature) {
        return new CandidatureConfirmeeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature);
    }
}
