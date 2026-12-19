package com.emsi.contratevent.ia;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** Le moteur d'analyse a commencé à traiter le CV. */
public record AnalyseDemarreeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature,
        UUID analyseId) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static AnalyseDemarreeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature, UUID analyseId) {
        return new AnalyseDemarreeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature, analyseId);
    }
}
