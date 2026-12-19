package com.emsi.contratevent.candidat;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** Le recruteur a fait évoluer le statut. notifierCandidat reprend la préférence du candidat (qu'il possède). */
public record StatutModifieEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature,
        String ancienStatut,
        String nouveauStatut,
        String note,
        boolean notifierCandidat) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static StatutModifieEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature, String ancienStatut, String nouveauStatut, String note, boolean notifierCandidat) {
        return new StatutModifieEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature, ancienStatut, nouveauStatut, note, notifierCandidat);
    }
}
