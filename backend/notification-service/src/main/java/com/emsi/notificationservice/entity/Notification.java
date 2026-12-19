package com.emsi.notificationservice.entity;

import com.emsi.notificationservice.enums.TypeNotification;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification", indexes = @Index(name = "idx_notification_destinataire", columnList = "destinataire_id"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Identifiant Keycloak du destinataire (candidat, recruteur ou administrateur). */
    @Column(name = "destinataire_id", nullable = false)
    private String destinataireId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeNotification type;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String texte;

    @Column(name = "date_creation", nullable = false)
    private Instant dateCreation;

    @Column(nullable = false)
    private boolean lue = false;

    protected Notification() {
        // requis par JPA
    }

    public Notification(String destinataireId, TypeNotification type, String titre, String texte) {
        this.destinataireId = destinataireId;
        this.type = type;
        this.titre = titre;
        this.texte = texte;
        this.dateCreation = Instant.now();
    }

    public UUID getId() { return id; }

    public String getDestinataireId() { return destinataireId; }

    public TypeNotification getType() { return type; }

    public String getTitre() { return titre; }

    public String getTexte() { return texte; }

    public Instant getDateCreation() { return dateCreation; }

    public boolean isLue() { return lue; }
    public void setLue(boolean lue) { this.lue = lue; }
}
