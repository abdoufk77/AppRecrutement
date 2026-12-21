package com.emsi.offreservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

/** Inscription d'un utilisateur (identifiant Keycloak) à un événement : conservée côté serveur. */
@Entity
@Table(name = "inscription_evenement",
        uniqueConstraints = @UniqueConstraint(columnNames = {"evenement_id", "utilisateur_id"}))
public class InscriptionEvenement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "evenement_id", nullable = false)
    private UUID evenementId;

    @Column(name = "utilisateur_id", nullable = false, length = 100)
    private String utilisateurId;

    @Column(name = "date_inscription", nullable = false)
    private Instant dateInscription = Instant.now();

    protected InscriptionEvenement() {
        // requis par JPA
    }

    public InscriptionEvenement(UUID evenementId, String utilisateurId) {
        this.evenementId = evenementId;
        this.utilisateurId = utilisateurId;
    }

    public UUID getId() { return id; }
    public UUID getEvenementId() { return evenementId; }
    public String getUtilisateurId() { return utilisateurId; }
    public Instant getDateInscription() { return dateInscription; }
}
