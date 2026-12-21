package com.emsi.notificationservice.saga;

import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.candidat.CandidatureConfirmeeEvent;
import com.emsi.contratevent.candidat.StatutModifieEvent;
import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.notificationservice.entity.Notification;
import com.emsi.notificationservice.enums.TypeNotification;
import com.emsi.notificationservice.inbox.InboxService;
import com.emsi.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Notification n'est plus appelée : elle RÉAGIT aux faits métier. Elle ne reçoit pas une « demande d'envoi »,
 * mais le fait candidature.confirmee (ou annulee, statut.modifie) et décide elle-même du message.
 * Dans une seule transaction : inbox + notification en base ; l'e-mail est envoyé dans la foulée (si SMTP KO,
 * tout est annulé et le message est rejoué).
 */
@Service
public class NotificationSagaService {

    private static final Logger log = LoggerFactory.getLogger(NotificationSagaService.class);

    private final NotificationRepository repository;
    private final InboxService inbox;
    private final EmailService emailService;

    public NotificationSagaService(NotificationRepository repository, InboxService inbox, EmailService emailService) {
        this.repository = repository;
        this.inbox = inbox;
        this.emailService = emailService;
    }

    @Transactional
    public void surCandidatureConfirmee(CandidatureConfirmeeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            log.info("candidature.confirmee {} déjà traité : ignoré", e.eventId());
            return;
        }
        CandidaturePayload c = e.candidature();
        String offre = libelleOffre(c);
        String titre = "Candidature bien reçue";
        String texte = "Votre candidature à " + offre + " est enregistrée. Son analyse a démarré.";
        repository.save(new Notification(destinataire(c), TypeNotification.CONFIRMATION, titre, texte));
        emailService.envoyer(c.candidatEmail(), titre + " — " + offre,
                "Bonjour " + nomComplet(c) + ",\n\n" + texte + "\n\nL'équipe AppRecrutement");
    }

    @Transactional
    public void surCandidatureAnnulee(CandidatureAnnuleeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        CandidaturePayload c = e.candidature();
        String titre = "Candidature annulée";
        String texte = "Votre candidature à " + libelleOffre(c) + " a été annulée : " + e.motif();
        repository.save(new Notification(destinataire(c), TypeNotification.CANDIDATURE, titre, texte));
        emailService.envoyer(c.candidatEmail(), titre,
                "Bonjour " + nomComplet(c) + ",\n\n" + texte + "\n\nL'équipe AppRecrutement");
    }

    /** Respecte la préférence du candidat (notifStatuts) portée par l'événement : le candidat la possède. */
    @Transactional
    public void surStatutModifie(StatutModifieEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        if (!e.notifierCandidat()) {
            log.info("Changement de statut {} : le candidat a désactivé ces notifications", e.candidature().id());
            return;
        }
        CandidaturePayload c = e.candidature();
        String offre = libelleOffre(c);
        String statut = e.nouveauStatut() == null ? "" : e.nouveauStatut();
        String titre;
        String texte;
        switch (statut) {
            case "ACCEPTEE" -> {
                titre = "Félicitations, candidature acceptée";
                texte = "Bonne nouvelle : votre candidature à " + offre + " a été acceptée.";
            }
            case "REFUSEE" -> {
                titre = "Candidature non retenue";
                texte = "Nous sommes désolés : votre candidature à " + offre + " n'a pas été retenue.";
            }
            case "PRESELECTIONNEE" -> {
                titre = "Vous êtes présélectionné(e)";
                texte = "Votre candidature à " + offre + " a été présélectionnée.";
            }
            case "EN_EVALUATION" -> {
                titre = "Candidature en cours d'évaluation";
                texte = "Votre candidature à " + offre + " est en cours d'évaluation par le recruteur.";
            }
            default -> {
                titre = "Votre candidature a évolué";
                texte = "Votre candidature à " + offre + " est maintenant « " + libelleStatut(statut) + " ».";
            }
        }
        if (e.note() != null && !e.note().isBlank()) {
            texte += " Message du recruteur : " + e.note().trim();
        }
        repository.save(new Notification(destinataire(c), TypeNotification.STATUT, titre, texte));
        // Un e-mail accompagne chaque évolution de statut (préférence du candidat déjà vérifiée plus haut).
        emailService.envoyer(c.candidatEmail(), titre + " — " + offre,
                "Bonjour " + nomComplet(c) + ",\n\n" + texte + "\n\nL'équipe AppRecrutement");
    }

    private String libelleStatut(String statut) {
        return switch (statut) {
            case "EN_ANALYSE" -> "en analyse";
            case "SOUMISE" -> "soumise";
            case "ANNULEE" -> "annulée";
            default -> statut.toLowerCase().replace('_', ' ');
        };
    }

    private String destinataire(CandidaturePayload c) {
        return c.candidatKeycloakId() != null ? c.candidatKeycloakId() : String.valueOf(c.candidatId());
    }

    private String libelleOffre(CandidaturePayload c) {
        if (c.offreTitre() == null) {
            return "l'offre " + c.offreId();
        }
        return "« " + c.offreTitre() + " »" + (c.offreEntreprise() != null ? " (" + c.offreEntreprise() + ")" : "");
    }

    private String nomComplet(CandidaturePayload c) {
        String nom = ((c.candidatPrenom() != null ? c.candidatPrenom() : "") + " "
                + (c.candidatNom() != null ? c.candidatNom() : "")).trim();
        return nom.isEmpty() ? "candidat" : nom;
    }
}
