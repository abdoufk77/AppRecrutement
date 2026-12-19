package com.emsi.contratevent.commun;

import java.time.Instant;
import java.util.UUID;

/**
 * Enveloppe commune à tous les événements (cinq champs imposés).
 * Chaque événement est un record qui implémente cette interface.
 */
public interface EnvelopeEvenement {

    /** Identifiant de cette occurrence : sert à détecter un rejeu (inbox). */
    UUID eventId();

    /** Version du contrat : 1 aujourd'hui. */
    int eventVersion();

    /** Date UTC de création, au format ISO-8601. */
    String occurredAt();

    /** Le processus : idempotencyKey de la candidature, constante d'un fait à l'autre. */
    String correlationId();

    /** eventId du message qui a déclenché celui-ci ; null pour un événement racine. */
    UUID causationId();

    static UUID occurrence() {
        return UUID.randomUUID();
    }

    static String maintenant() {
        return Instant.now().toString();
    }
}
