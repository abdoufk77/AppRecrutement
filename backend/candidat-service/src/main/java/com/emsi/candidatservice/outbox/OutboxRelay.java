package com.emsi.candidatservice.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Relais : renvoie périodiquement les lignes restées « à envoyer » (broker indisponible, crash après commit).
 * Au moins une fois : un doublon éventuel est absorbé côté consommateur par l'inbox (processed_event).
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxMarqueur marqueur;
    private final long ageMinimalSecondes;

    public OutboxRelay(OutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate,
                       OutboxMarqueur marqueur,
                       @Value("${outbox.relay.age-minimal-secondes:10}") long ageMinimalSecondes) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.marqueur = marqueur;
        this.ageMinimalSecondes = ageMinimalSecondes;
    }

    @Scheduled(fixedDelayString = "${outbox.relay.delai-ms:5000}")
    public void relayer() {
        Instant limite = Instant.now().minusSeconds(ageMinimalSecondes);
        List<OutboxEvent> enAttente = repository.enAttente(limite, PageRequest.of(0, 100));
        for (OutboxEvent ligne : enAttente) {
            try {
                kafkaTemplate.send(ligne.getTopic(), ligne.getClePartition(), ligne.getPayload())
                        .get(5, TimeUnit.SECONDS);
                marqueur.marquerEnvoye(ligne.getId());
                log.info("Relais outbox : événement {} renvoyé sur {}", ligne.getEventId(), ligne.getTopic());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Relais outbox : broker injoignable, nouvelle tentative au prochain passage ({})", e.toString());
                return;
            }
        }
    }
}
