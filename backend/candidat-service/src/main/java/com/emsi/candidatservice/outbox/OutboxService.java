package com.emsi.candidatservice.outbox;

import com.emsi.contratevent.commun.EnvelopeEvenement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

/**
 * Point d'entrée unique pour publier un événement : écriture dans outbox_event dans la transaction métier
 * (obligatoire : MANDATORY), puis envoi à Kafka seulement après le commit.
 */
@Service
public class OutboxService {

    private final OutboxEventRepository repository;
    private final OutboxPublisher publisher;
    private final JsonMapper jsonMapper;

    public OutboxService(OutboxEventRepository repository, OutboxPublisher publisher, JsonMapper jsonMapper) {
        this.repository = repository;
        this.publisher = publisher;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void ecrire(String topic, String cle, EnvelopeEvenement evenement) {
        // Une seule sérialisation : ce texte est celui conservé en base ET celui envoyé au broker.
        String payload = jsonMapper.writeValueAsString(evenement);
        OutboxEvent ligne = repository.save(new OutboxEvent(evenement.eventId(), cle, topic, payload));
        Long id = ligne.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publisher.envoyer(id, topic, cle, payload);
            }
        });
    }
}
