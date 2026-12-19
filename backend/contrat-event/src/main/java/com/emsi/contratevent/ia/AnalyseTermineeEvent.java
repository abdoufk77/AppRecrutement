package com.emsi.contratevent.ia;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;
import java.util.List;
import java.util.UUID;

/** Résultat de l'analyse du CV, publié par ia-service qui en est propriétaire. */
public record AnalyseTermineeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature,
        UUID analyseId,
        Double score,
        List<String> competences,
        String justification) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static AnalyseTermineeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature, UUID analyseId, Double score, List<String> competences, String justification) {
        return new AnalyseTermineeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature, analyseId, score, competences, justification);
    }
}
