package com.emsi.iaservice.entity;

import jakarta.persistence.CollectionTable;
import com.emsi.iaservice.enums.StatutAnalyse;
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
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "analyse_cv")
public class AnalyseCv {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Référence logique vers candidat-service (pas de clé étrangère inter-bases). */
    @Column(name = "candidature_id", nullable = false)
    private UUID candidatureId;

    /** Référence logique vers candidat-service (pas de clé étrangère inter-bases). */
    @Column(name = "cv_id", nullable = false)
    private UUID cvId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "analyse_cv_competences", joinColumns = @JoinColumn(name = "analyse_cv_id"))
    @Column(name = "competence", nullable = false)
    private List<String> competences = new ArrayList<>();

    private Double score;

    @Column(columnDefinition = "TEXT")
    private String justification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutAnalyse statut = StatutAnalyse.EN_ATTENTE;

    /** Identifiant du processus de candidature (saga) ; null si l'analyse a été créée à la main par l'API REST. */
    @Column(name = "correlation_id", length = 255)
    private String correlationId;

    /** Candidature « figée » reçue dans offre.validee, rejouée telle quelle dans les événements d'analyse. */
    @Column(name = "candidature_json", columnDefinition = "TEXT")
    private String candidatureJson;

    protected AnalyseCv() {
        // requis par JPA
    }

    public AnalyseCv(UUID candidatureId, UUID cvId) {
        this.candidatureId = candidatureId;
        this.cvId = cvId;
    }

    public AnalyseCv(UUID candidatureId, UUID cvId, String correlationId, String candidatureJson) {
        this(candidatureId, cvId);
        this.correlationId = correlationId;
        this.candidatureJson = candidatureJson;
    }

    public String getCorrelationId() { return correlationId; }
    public String getCandidatureJson() { return candidatureJson; }

    public UUID getId() { return id; }
    public UUID getCandidatureId() { return candidatureId; }
    public UUID getCvId() { return cvId; }

    public List<String> getCompetences() { return competences; }
    public void setCompetences(List<String> competences) { this.competences = new ArrayList<>(competences); }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public String getJustification() { return justification; }
    public void setJustification(String justification) { this.justification = justification; }

    public StatutAnalyse getStatut() { return statut; }
    public void setStatut(StatutAnalyse statut) { this.statut = statut; }
}
