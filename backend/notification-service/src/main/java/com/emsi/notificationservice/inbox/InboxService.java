package com.emsi.notificationservice.inbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Garde d'idempotence des consommateurs. À appeler EN PREMIER dans la transaction du consommateur : si l'effet
 * métier échoue, tout (y compris cette marque) est annulé et le rejeu est possible ; sinon la marque et l'effet
 * sont validés ensemble.
 */
@Service
public class InboxService {

    private final ProcessedEventRepository repository;

    public InboxService(ProcessedEventRepository repository) {
        this.repository = repository;
    }

    /** @return true si l'événement est nouveau (à traiter) ; false si c'est un doublon (à ignorer sans bruit). */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean marquerTraite(UUID eventId) {
        return repository.inserer(eventId) == 1;
    }
}
