package com.emsi.notificationservice.inbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Mémoire des événements déjà traités (inbox) : la clé primaire est l'eventId. */
@Entity
@Table(name = "processed_event")
public class ProcessedEvent {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "traite_le", nullable = false)
    private Instant traiteLe = Instant.now();

    protected ProcessedEvent() {
        // requis par JPA
    }

    public UUID getEventId() { return eventId; }
    public Instant getTraiteLe() { return traiteLe; }
}
