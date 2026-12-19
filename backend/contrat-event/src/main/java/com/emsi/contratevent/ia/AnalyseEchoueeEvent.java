package com.emsi.contratevent.ia;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** L'analyse n'a pas pu aboutir (analyseId peut être null si aucun CV n'était joint). */
public record AnalyseEchoueeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature,
        UUID analyseId,
        String motif) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static AnalyseEchoueeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature, UUID analyseId, String motif) {
        return new AnalyseEchoueeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature, analyseId, motif);
    }
}
