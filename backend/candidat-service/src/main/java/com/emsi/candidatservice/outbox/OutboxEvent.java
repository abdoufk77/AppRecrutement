package com.emsi.candidatservice.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Ligne de la boîte d'envoi (pattern Outbox). Écrite dans la MÊME transaction que le changement métier,
 * envoyée à Kafka après le commit. Entité technique : elle vit dans ce sous-paquet, séparée du domaine.
 * statut : 0 = à envoyer, 1 = envoyé (acquitté par le broker).
 */
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    public static final int A_ENVOYER = 0;
    public static final int ENVOYE = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "cle_partition", nullable = false, length = 100)
    private String clePartition;

    @Column(nullable = false, length = 150)
    private String topic;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(nullable = false)
    private int statut = A_ENVOYER;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe = Instant.now();

    @Column(name = "envoye_le")
    private Instant envoyeLe;

    protected OutboxEvent() {
        // requis par JPA
    }

    public OutboxEvent(UUID eventId, String clePartition, String topic, String payload) {
        this.eventId = eventId;
        this.clePartition = clePartition;
        this.topic = topic;
        this.payload = payload;
    }

    public Long getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getClePartition() { return clePartition; }
    public String getTopic() { return topic; }
    public String getPayload() { return payload; }
    public int getStatut() { return statut; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getEnvoyeLe() { return envoyeLe; }
}
