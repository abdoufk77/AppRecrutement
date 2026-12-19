package com.emsi.offreservice.entity;

import com.emsi.offreservice.enums.TypeEvenement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

/** Forum, job dating ou webinaire annoncé aux candidats. */
@Entity
@Table(name = "evenement")
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, length = 150)
    private String organisateur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeEvenement type;

    @Column(name = "date_evenement", nullable = false)
    private LocalDateTime dateEvenement;

    @Column(nullable = false, length = 200)
    private String lieu;

    @Column(name = "en_ligne", nullable = false)
    private boolean enLigne;

    @Column(columnDefinition = "TEXT")
    private String description;

    protected Evenement() {
        // requis par JPA
    }

    public Evenement(String titre, String organisateur, TypeEvenement type, LocalDateTime dateEvenement,
                     String lieu, boolean enLigne, String description) {
        this.titre = titre;
        this.organisateur = organisateur;
        this.type = type;
        this.dateEvenement = dateEvenement;
        this.lieu = lieu;
        this.enLigne = enLigne;
        this.description = description;
    }

    public UUID getId() { return id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getOrganisateur() { return organisateur; }
    public void setOrganisateur(String organisateur) { this.organisateur = organisateur; }

    public TypeEvenement getType() { return type; }
    public void setType(TypeEvenement type) { this.type = type; }

    public LocalDateTime getDateEvenement() { return dateEvenement; }
    public void setDateEvenement(LocalDateTime dateEvenement) { this.dateEvenement = dateEvenement; }

    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }

    public boolean isEnLigne() { return enLigne; }
    public void setEnLigne(boolean enLigne) { this.enLigne = enLigne; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
