package com.emsi.contratevent.candidat;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** Racine de la saga : la candidature vient d'être enregistrée (statut EN_ATTENTE_OFFRE). */
public record CandidatureCreeeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static CandidatureCreeeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature) {
        return new CandidatureCreeeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature);
    }
}
