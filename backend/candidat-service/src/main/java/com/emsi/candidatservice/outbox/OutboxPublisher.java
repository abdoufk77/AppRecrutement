package com.emsi.candidatservice.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Envoi immédiat, déclenché APRÈS le commit. Un échec n'est jamais fatal : la ligne reste « à envoyer »
 * et le relais ({@link OutboxRelay}) la reprendra. Aucun accès base ici (la transaction est déjà terminée).
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxMarqueur marqueur;

    public OutboxPublisher(KafkaTemplate<String, String> kafkaTemplate, OutboxMarqueur marqueur) {
        this.kafkaTemplate = kafkaTemplate;
        this.marqueur = marqueur;
    }

    public void envoyer(Long id, String topic, String cle, String payload) {
        try {
            kafkaTemplate.send(topic, cle, payload).whenComplete((resultat, erreur) -> {
                if (erreur != null) {
                    log.error("Publication Kafka échouée (la ligne outbox {} sera reprise par le relais) topic={} cle={} cause={}",
                            id, topic, cle, erreur.toString());
                    return;
                }
                try {
                    marqueur.marquerEnvoye(id);
                } catch (RuntimeException e) {
                    log.error("Ligne outbox {} envoyée mais non marquée (sera renvoyée, l'inbox absorbera le doublon) : {}",
                            id, e.toString());
                }
            });
        } catch (RuntimeException e) {
            log.error("Publication Kafka impossible (la ligne outbox {} sera reprise par le relais) topic={} cle={} cause={}",
                    id, topic, cle, e.toString());
        }
    }
}
