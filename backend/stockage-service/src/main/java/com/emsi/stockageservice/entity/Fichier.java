package com.emsi.stockageservice.entity;

import com.emsi.stockageservice.enums.TypeFichier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Métadonnées d'un fichier ; le contenu lui-même est conservé dans le stockage objet. */
@Entity
@Table(name = "fichier")
public class Fichier {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "nom_fichier", nullable = false)
    private String nomFichier;

    @Column(nullable = false, length = 100)
    private String bucket;

    @Column(name = "cle_objet", nullable = false, unique = true)
    private String cleObjet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeFichier type;

    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    @Column(nullable = false)
    private long taille;

    @Column(name = "date_upload", nullable = false)
    private Instant dateUpload;

    /** Identifiant Keycloak de l'utilisateur qui a déposé le fichier (null pour les fichiers antérieurs). */
    @Column(name = "proprietaire", length = 100)
    private String proprietaire;

    protected Fichier() {
        // requis par JPA
    }

    public Fichier(String nomFichier, String bucket, String cleObjet, TypeFichier type,
                   String contentType, long taille) {
        this.nomFichier = nomFichier;
        this.bucket = bucket;
        this.cleObjet = cleObjet;
        this.type = type;
        this.contentType = contentType;
        this.taille = taille;
        this.dateUpload = Instant.now();
    }

    public UUID getId() { return id; }
    public String getNomFichier() { return nomFichier; }
    public String getBucket() { return bucket; }
    public String getCleObjet() { return cleObjet; }
    public TypeFichier getType() { return type; }
    public String getContentType() { return contentType; }
    public long getTaille() { return taille; }
    public Instant getDateUpload() { return dateUpload; }
    public String getProprietaire() { return proprietaire; }
    public void setProprietaire(String proprietaire) { this.proprietaire = proprietaire; }
}
