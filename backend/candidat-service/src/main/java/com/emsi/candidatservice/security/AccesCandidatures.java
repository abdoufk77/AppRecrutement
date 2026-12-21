package com.emsi.candidatservice.security;

import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.exception.ResourceNotFoundException;
import com.emsi.candidatservice.feignclient.ProfilsRecruteurs;
import com.emsi.candidatservice.repository.CandidatRepository;
import com.emsi.candidatservice.vue.CandidatureVue;
import com.emsi.candidatservice.vue.CandidatureVueRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Règles de propriété des candidatures et des profils candidats (qui peut lire / modifier quoi). */
@Component
public class AccesCandidatures {

    /** Périmètre de lecture : un champ non nul est imposé comme filtre. */
    public record Portee(UUID candidatId, UUID recruteurId) {
    }

    private final CandidatRepository candidats;
    private final CandidatureVueRepository vues;
    private final ProfilsRecruteurs recruteurs;

    public AccesCandidatures(CandidatRepository candidats, CandidatureVueRepository vues, ProfilsRecruteurs recruteurs) {
        this.candidats = candidats;
        this.vues = vues;
        this.recruteurs = recruteurs;
    }

    private UUID candidatCourant(Acces acces) {
        if (acces.id() == null) {
            throw Acces.interdit("Authentification requise");
        }
        return candidats.findByKeycloakId(acces.id()).map(Candidat::getId).orElse(null);
    }

    private UUID recruteurCourant(Acces acces) {
        return acces.id() == null ? null : recruteurs.idParKeycloak(acces.id());
    }

    /** Dépôt d'une candidature : le candidat ne postule que pour lui-même. */
    public void verifierPostulant(UUID candidatId) {
        Acces acces = Acces.courant();
        if (acces.toutPermis()) {
            return;
        }
        if (!candidatId.equals(candidatCourant(acces))) {
            throw Acces.interdit("Vous ne pouvez postuler qu'avec votre propre profil candidat");
        }
    }

    /** Périmètre imposé aux listes de candidatures. */
    public Portee portee(UUID candidatIdDemande) {
        Acces acces = Acces.courant();
        if (acces.toutPermis()) {
            return new Portee(null, null);
        }
        UUID moiCandidat = acces.candidat() ? candidatCourant(acces) : null;
        if (moiCandidat != null && moiCandidat.equals(candidatIdDemande)) {
            return new Portee(moiCandidat, null);
        }
        if (acces.recruteur()) {
            UUID moiRecruteur = recruteurCourant(acces);
            if (moiRecruteur == null) {
                throw Acces.interdit("Aucun profil recruteur ne correspond à ce compte");
            }
            return new Portee(null, moiRecruteur);
        }
        if (acces.candidat()) {
            if (moiCandidat == null) {
                throw Acces.interdit("Aucun profil candidat ne correspond à ce compte");
            }
            if (candidatIdDemande != null) {
                throw Acces.interdit("Vous ne pouvez consulter que vos propres candidatures");
            }
            return new Portee(moiCandidat, null);
        }
        throw Acces.interdit("Accès refusé");
    }

    private CandidatureVue vue(UUID candidatureId) {
        return vues.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + candidatureId));
    }

    /** Lecture : le candidat concerné, le recruteur de l'offre ou un administrateur. */
    public void verifierLecture(UUID candidatureId) {
        Acces acces = Acces.courant();
        if (acces.toutPermis()) {
            return;
        }
        CandidatureVue v = vue(candidatureId);
        if (acces.candidat() && v.getCandidatId().equals(candidatCourant(acces))) {
            return;
        }
        if (acces.recruteur() && v.getRecruteurId() != null && v.getRecruteurId().equals(recruteurCourant(acces))) {
            return;
        }
        throw Acces.interdit("Cette candidature ne vous appartient pas");
    }

    /** Décision (changement de statut) : le recruteur de l'offre ou un administrateur. */
    public void verifierDecision(UUID candidatureId) {
        Acces acces = Acces.courant();
        if (acces.toutPermis()) {
            return;
        }
        CandidatureVue v = vue(candidatureId);
        if (acces.recruteur() && v.getRecruteurId() != null && v.getRecruteurId().equals(recruteurCourant(acces))) {
            return;
        }
        throw Acces.interdit("Seul le recruteur de cette offre peut modifier le statut");
    }

    /** Retrait : le candidat qui a postulé (ou un administrateur). */
    public void verifierRetrait(UUID candidatureId) {
        Acces acces = Acces.courant();
        if (acces.toutPermis()) {
            return;
        }
        CandidatureVue v = vue(candidatureId);
        if (acces.candidat() && v.getCandidatId().equals(candidatCourant(acces))) {
            return;
        }
        throw Acces.interdit("Vous ne pouvez retirer que vos propres candidatures");
    }

    /** Profil candidat : modifiable par lui-même ou un administrateur ; lisible aussi par les recruteurs. */
    public void verifierProfil(UUID candidatId, boolean lectureSeule) {
        Acces acces = Acces.courant();
        if (acces.toutPermis() || (lectureSeule && acces.recruteur())) {
            return;
        }
        if (acces.candidat() && candidatId.equals(candidatCourant(acces))) {
            return;
        }
        throw Acces.interdit("Ce profil candidat ne vous appartient pas");
    }
}
