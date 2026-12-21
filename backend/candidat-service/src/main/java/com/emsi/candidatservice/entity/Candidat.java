package com.emsi.candidatservice.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "candidat")
public class Candidat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "keycloak_id", nullable = false, unique = true)
    private String keycloakId;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(length = 20)
    private String telephone;

    /** Intitulé du profil, par exemple « Élève-ingénieur en génie logiciel ». */
    @Column(length = 200)
    private String titre;

    @Column(length = 100)
    private String ville;

    @Column(length = 100)
    private String disponibilite;

    @Column(name = "lien_profil", length = 255)
    private String lienProfil;

    /** Référence vers le CV dans stockage-service (identifiant du fichier). */
    @Column(name = "cv_id")
    private UUID cvId;

    @Column(name = "notif_statuts", nullable = false)
    private boolean notifStatuts = true;

    @Column(name = "notif_recommandations", nullable = false)
    private boolean notifRecommandations = true;

    @Column(nullable = false)
    private boolean actif = true;

    @ElementCollection
    @CollectionTable(name = "candidat_competence", joinColumns = @JoinColumn(name = "candidat_id"))
    @Column(name = "competence", nullable = false, length = 100)
    @OrderColumn(name = "rang")
    private List<String> competences = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "candidat_formation", joinColumns = @JoinColumn(name = "candidat_id"))
    @OrderColumn(name = "rang")
    private List<Formation> formations = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "candidat_experience", joinColumns = @JoinColumn(name = "candidat_id"))
    @OrderColumn(name = "rang")
    private List<ExperienceProfessionnelle> experiences = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "candidat_projet", joinColumns = @JoinColumn(name = "candidat_id"))
    @OrderColumn(name = "rang")
    private List<Projet> projets = new ArrayList<>();

    /** Date de création du profil (null pour les profils créés avant l'ajout de cette colonne). */
    @Column(name = "date_inscription")
    private Instant dateInscription = Instant.now();

    protected Candidat() {
        // requis par JPA
    }

    public Candidat(String keycloakId, String nom, String prenom, String email, String telephone) {
        this.keycloakId = keycloakId;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.telephone = telephone;
    }

    public void remplacerCompetences(List<String> valeurs) {
        competences.clear();
        competences.addAll(valeurs);
    }

    public void remplacerFormations(List<Formation> valeurs) {
        formations.clear();
        formations.addAll(valeurs);
    }

    public void remplacerExperiences(List<ExperienceProfessionnelle> valeurs) {
        experiences.clear();
        experiences.addAll(valeurs);
    }

    public void remplacerProjets(List<Projet> valeurs) {
        projets.clear();
        projets.addAll(valeurs);
    }

    public UUID getId() { return id; }

    public String getKeycloakId() { return keycloakId; }
    public void setKeycloakId(String keycloakId) { this.keycloakId = keycloakId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getDisponibilite() { return disponibilite; }
    public void setDisponibilite(String disponibilite) { this.disponibilite = disponibilite; }

    public String getLienProfil() { return lienProfil; }
    public void setLienProfil(String lienProfil) { this.lienProfil = lienProfil; }

    public UUID getCvId() { return cvId; }
    public void setCvId(UUID cvId) { this.cvId = cvId; }

    public boolean isNotifStatuts() { return notifStatuts; }
    public void setNotifStatuts(boolean notifStatuts) { this.notifStatuts = notifStatuts; }

    public boolean isNotifRecommandations() { return notifRecommandations; }
    public void setNotifRecommandations(boolean notifRecommandations) { this.notifRecommandations = notifRecommandations; }

    public Instant getDateInscription() { return dateInscription; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public List<String> getCompetences() { return competences; }
    public List<Formation> getFormations() { return formations; }
    public List<ExperienceProfessionnelle> getExperiences() { return experiences; }
    public List<Projet> getProjets() { return projets; }
}
