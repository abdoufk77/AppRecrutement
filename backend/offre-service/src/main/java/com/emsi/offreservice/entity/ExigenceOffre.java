package com.emsi.offreservice.entity;

import com.emsi.offreservice.enums.TypeExigence;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "exigence_offre")
public class ExigenceOffre {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offre_id", nullable = false)
    private Offre offre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeExigence type;

    @Column(nullable = false)
    private String libelle;

    /** Position d'affichage dans l'offre. */
    @Column(nullable = false)
    private int ordre;

    protected ExigenceOffre() {
        // requis par JPA
    }

    public ExigenceOffre(TypeExigence type, String libelle, int ordre) {
        this.type = type;
        this.libelle = libelle;
        this.ordre = ordre;
    }

    public UUID getId() { return id; }

    public Offre getOffre() { return offre; }
    void setOffre(Offre offre) { this.offre = offre; }

    public TypeExigence getType() { return type; }

    public String getLibelle() { return libelle; }

    public int getOrdre() { return ordre; }
}
