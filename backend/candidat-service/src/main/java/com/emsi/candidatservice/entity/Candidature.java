package com.emsi.candidatservice.entity;

import com.emsi.candidatservice.enums.StatutCandidature;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Un candidat ne peut postuler qu'une seule fois à une même offre. */
@Entity
@Table(name = "candidature",
        uniqueConstraints = @UniqueConstraint(name = "uk_candidature_candidat_offre",
                columnNames = {"candidat_id", "offre_id"}))
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidat_id", nullable = false)
    private Candidat candidat;

    /** Référence vers offre-service (simple identifiant, sans clé étrangère). */
    @Column(name = "offre_id", nullable = false)
    private UUID offreId;

    /** CV joint à cette candidature (identifiant du fichier dans stockage-service). */
    @Column(name = "cv_id")
    private UUID cvId;

    @Column(columnDefinition = "TEXT")
    private String message;

    /**
     * Clé envoyée par le client dans l'en-tête idempotencyKey : empêche une double création.
     * Nullable en base seulement pour accepter d'éventuelles lignes déjà existantes.
     */
    @Column(name = "idempotency_key", unique = true, length = 255)
    private String idempotencyKey;

    @Column(name = "date_candidature", nullable = false)
    private Instant dateCandidature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCandidature statut = StatutCandidature.EN_ATTENTE_OFFRE;

    @ElementCollection
    @CollectionTable(name = "candidature_historique", joinColumns = @JoinColumn(name = "candidature_id"))
    @OrderColumn(name = "rang")
    private List<HistoriqueStatut> historique = new ArrayList<>();

    protected Candidature() {
        // requis par JPA
    }

    public Candidature(Candidat candidat, UUID offreId, UUID cvId, String message, String idempotencyKey) {
        this.candidat = candidat;
        this.idempotencyKey = idempotencyKey;
        this.offreId = offreId;
        this.cvId = cvId;
        this.message = message;
        this.dateCandidature = Instant.now();
        this.historique.add(new HistoriqueStatut(StatutCandidature.EN_ATTENTE_OFFRE, this.dateCandidature,
                "Candidature enregistrée, validation de l'offre en cours."));
    }

    /** Change le statut et ajoute la ligne correspondante à l'historique. */
    public void changerStatut(StatutCandidature nouveau, String note) {
        this.statut = nouveau;
        this.historique.add(new HistoriqueStatut(nouveau, Instant.now(), note));
    }

    /** Ajoute une ligne d'historique (le statut lui-même est changé par UPDATE conditionnel, voir le repository). */
    public void ajouterHistorique(StatutCandidature statut, String note) {
        this.historique.add(new HistoriqueStatut(statut, Instant.now(), note));
    }

    public UUID getId() { return id; }

    public Candidat getCandidat() { return candidat; }

    public UUID getOffreId() { return offreId; }

    public UUID getCvId() { return cvId; }

    public String getMessage() { return message; }

    public String getIdempotencyKey() { return idempotencyKey; }

    public Instant getDateCandidature() { return dateCandidature; }

    public StatutCandidature getStatut() { return statut; }

    public List<HistoriqueStatut> getHistorique() { return historique; }
}
