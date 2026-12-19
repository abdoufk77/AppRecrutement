package com.emsi.notificationservice.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envoi d'e-mails (Mailpit en local : SMTP localhost:1025, interface http://localhost:8025).
 * Une erreur d'envoi remonte : le message Kafka est alors rejoué (3 tentatives) puis consigné en ERROR.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String expediteur;

    public EmailService(ObjectProvider<JavaMailSender> mailSender,
                        @Value("${notification.email.expediteur:no-reply@apprecrutement.local}") String expediteur) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
    }

    public void envoyer(String destinataire, String sujet, String texte) {
        if (destinataire == null || destinataire.isBlank()) {
            log.warn("E-mail « {} » ignoré : aucune adresse de destinataire", sujet);
            return;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("E-mail « {} » non envoyé : aucun serveur SMTP configuré (spring.mail.host)", sujet);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(expediteur);
        message.setTo(destinataire);
        message.setSubject(sujet);
        message.setText(texte);
        sender.send(message);
        log.info("E-mail « {} » envoyé à {}", sujet, destinataire);
    }
}
