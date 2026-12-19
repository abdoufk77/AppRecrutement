package com.emsi.contratevent.candidat;

import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.EnvelopeEvenement;

import java.util.UUID;

/** La candidature est annulée (offre refusée ou archivée, retrait par le candidat). */
public record CandidatureAnnuleeEvent(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        String correlationId,
        UUID causationId,
        CandidaturePayload candidature,
        String motif) implements EnvelopeEvenement {

    /** @param causationId eventId du message déclencheur, ou null pour un événement racine */
    public static CandidatureAnnuleeEvent creer(String correlationId, UUID causationId, CandidaturePayload candidature, String motif) {
        return new CandidatureAnnuleeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, causationId, candidature, motif);
    }
}
