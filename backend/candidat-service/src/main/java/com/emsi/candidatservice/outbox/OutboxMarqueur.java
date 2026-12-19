package com.emsi.candidatservice.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Marque une ligne « envoyée » dans une transaction dédiée, indépendante de la transaction métier (déjà terminée). */
@Component
public class OutboxMarqueur {

    private final OutboxEventRepository repository;

    public OutboxMarqueur(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void marquerEnvoye(Long id) {
        repository.marquerEnvoye(id, Instant.now());
    }
}
