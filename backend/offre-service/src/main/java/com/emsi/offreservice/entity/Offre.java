package com.emsi.offreservice.entity;

import com.emsi.offreservice.enums.StatutOffre;
import com.emsi.offreservice.enums.TypeContrat;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "offre")
public class Offre {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Référence vers recruteur-service (simple identifiant : pas de clé étrangère entre bases). */
    @Column(name = "recruteur_id", nullable = false)
    private UUID recruteurId;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, length = 150)
    private String entreprise;

    @Column(nullable = false, length = 100)
    private String ville;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_contrat", nullable = false, length = 20)
    private TypeContrat typeContrat;

    @Column(nullable = false, length = 100)
    private String domaine;

    @Column(length = 50)
    private String duree;

    @Column(name = "niveau_etude", length = 100)
    private String niveauEtude;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "date_publication")
    private LocalDate datePublication;

    @Column(name = "date_limite")
    private LocalDate dateLimite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutOffre statut = StatutOffre.BROUILLON;

    @OneToMany(mappedBy = "offre", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<ExigenceOffre> exigences = new ArrayList<>();

    protected Offre() {
        // requis par JPA
    }

    public Offre(UUID recruteurId) {
        this.recruteurId = recruteurId;
    }

    /** Remplace toutes les exigences (les anciennes sont supprimées grâce à orphanRemoval). */
    public void remplacerExigences(List<ExigenceOffre> nouvelles) {
        exigences.clear();
        for (ExigenceOffre e : nouvelles) {
            e.setOffre(this);
            exigences.add(e);
        }
    }

    public UUID getId() { return id; }

    public UUID getRecruteurId() { return recruteurId; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getEntreprise() { return entreprise; }
    public void setEntreprise(String entreprise) { this.entreprise = entreprise; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public TypeContrat getTypeContrat() { return typeContrat; }
    public void setTypeContrat(TypeContrat typeContrat) { this.typeContrat = typeContrat; }

    public String getDomaine() { return domaine; }
    public void setDomaine(String domaine) { this.domaine = domaine; }

    public String getDuree() { return duree; }
    public void setDuree(String duree) { this.duree = duree; }

    public String getNiveauEtude() { return niveauEtude; }
    public void setNiveauEtude(String niveauEtude) { this.niveauEtude = niveauEtude; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getDatePublication() { return datePublication; }
    public void setDatePublication(LocalDate datePublication) { this.datePublication = datePublication; }

    public LocalDate getDateLimite() { return dateLimite; }
    public void setDateLimite(LocalDate dateLimite) { this.dateLimite = dateLimite; }

    public StatutOffre getStatut() { return statut; }
    public void setStatut(StatutOffre statut) { this.statut = statut; }

    public List<ExigenceOffre> getExigences() { return exigences; }
}
