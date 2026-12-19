package com.emsi.candidatservice.vue;

import com.emsi.candidatservice.entity.HistoriqueStatut;
import com.emsi.candidatservice.enums.StatutCandidature;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Modèle de LECTURE (CQRS) d'une candidature : une ligne = ce que l'écran « détail » doit afficher,
 * sans aucune jointure ni appel à un autre service. Table distincte de {@code candidature} (modèle d'écriture).
 * Elle naît dans la transaction du POST, puis se complète par projection des événements Kafka.
 * Les informations de l'offre y sont dénormalisées : elles appartiennent à offre-service.
 */
@Entity
@Table(name = "candidature_vue")
public class CandidatureVue {

    @Id
    private UUID id;

    @Column(name = "candidat_id", nullable = false)
    private UUID candidatId;

    @Column(name = "candidat_nom")
    private String candidatNom;

    @Column(name = "candidat_prenom")
    private String candidatPrenom;

    @Column(name = "candidat_email")
    private String candidatEmail;

    @Column(name = "offre_id", nullable = false)
    private UUID offreId;

    @Column(name = "offre_titre")
    private String offreTitre;

    @Column(name = "offre_entreprise")
    private String offreEntreprise;

    @Column(name = "offre_ville")
    private String offreVille;

    @Column(name = "offre_type_contrat", length = 30)
    private String offreTypeContrat;

    @Column(name = "offre_date_limite", length = 10)
    private String offreDateLimite;

    @Column(name = "recruteur_id")
    private UUID recruteurId;

    @Column(name = "cv_id")
    private UUID cvId;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "date_candidature", nullable = false)
    private Instant dateCandidature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCandidature statut;

    @Column(name = "analyse_score")
    private Double analyseScore;

    @Column(name = "mis_a_jour_le", nullable = false)
    private Instant misAJourLe = Instant.now();

    @ElementCollection
    @CollectionTable(name = "candidature_vue_historique", joinColumns = @JoinColumn(name = "candidature_id"))
    @OrderColumn(name = "rang")
    private List<HistoriqueStatut> historique = new ArrayList<>();

    protected CandidatureVue() {
        // requis par JPA
    }

    public CandidatureVue(UUID id, UUID candidatId, UUID offreId, Instant dateCandidature, StatutCandidature statut) {
        this.id = id;
        this.candidatId = candidatId;
        this.offreId = offreId;
        this.dateCandidature = dateCandidature;
        this.statut = statut;
    }

    /** Avance le statut (jamais en arrière) et trace la ligne d'historique. */
    public boolean avancerStatut(StatutCandidature nouveau, Instant date, String note) {
        if (nouveau.rang() <= statut.rang()) {
            return false;
        }
        this.statut = nouveau;
        this.historique.add(new HistoriqueStatut(nouveau, date, note));
        this.misAJourLe = Instant.now();
        return true;
    }

    public void ajouterHistoriqueInitial(String note) {
        this.historique.add(new HistoriqueStatut(statut, dateCandidature, note));
    }

    public void completerOffre(String titre, String entreprise, String ville, String typeContrat,
                               String dateLimite, UUID recruteurId) {
        this.offreTitre = titre;
        this.offreEntreprise = entreprise;
        this.offreVille = ville;
        this.offreTypeContrat = typeContrat;
        this.offreDateLimite = dateLimite;
        this.recruteurId = recruteurId;
        this.misAJourLe = Instant.now();
    }

    public void completerCandidat(String nom, String prenom, String email, UUID cvId, String message) {
        this.candidatNom = nom;
        this.candidatPrenom = prenom;
        this.candidatEmail = email;
        this.cvId = cvId;
        this.message = message;
    }

    public void definirScore(Double score) {
        this.analyseScore = score;
        this.misAJourLe = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCandidatId() { return candidatId; }
    public String getCandidatNom() { return candidatNom; }
    public String getCandidatPrenom() { return candidatPrenom; }
    public String getCandidatEmail() { return candidatEmail; }
    public UUID getOffreId() { return offreId; }
    public String getOffreTitre() { return offreTitre; }
    public String getOffreEntreprise() { return offreEntreprise; }
    public String getOffreVille() { return offreVille; }
    public String getOffreTypeContrat() { return offreTypeContrat; }
    public String getOffreDateLimite() { return offreDateLimite; }
    public UUID getRecruteurId() { return recruteurId; }
    public UUID getCvId() { return cvId; }
    public String getMessage() { return message; }
    public Instant getDateCandidature() { return dateCandidature; }
    public StatutCandidature getStatut() { return statut; }
    public Double getAnalyseScore() { return analyseScore; }
    public Instant getMisAJourLe() { return misAJourLe; }
    public List<HistoriqueStatut> getHistorique() { return historique; }
}
