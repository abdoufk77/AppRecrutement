package com.emsi.notificationservice.service;

import com.emsi.notificationservice.dto.CompteurResponse;
import com.emsi.notificationservice.dto.NotificationRequest;
import com.emsi.notificationservice.dto.NotificationResponse;
import com.emsi.notificationservice.entity.Notification;
import com.emsi.notificationservice.enums.TypeNotification;
import com.emsi.notificationservice.exception.ResourceNotFoundException;
import com.emsi.notificationservice.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public NotificationResponse creer(NotificationRequest request) {
        Notification notification = new Notification(request.destinataireId().trim(), request.type(),
                request.titre().trim(), request.texte());
        return NotificationResponse.from(repository.save(notification));
    }

    /** Notifications d'un destinataire, la plus récente d'abord ; filtres facultatifs lue / type. */
    public List<NotificationResponse> lister(String destinataireId, Boolean lue, TypeNotification type) {
        List<Notification> resultat;
        if (lue != null && type != null) {
            resultat = repository.findByDestinataireIdAndLueAndTypeOrderByDateCreationDesc(destinataireId, lue, type);
        } else if (lue != null) {
            resultat = repository.findByDestinataireIdAndLueOrderByDateCreationDesc(destinataireId, lue);
        } else if (type != null) {
            resultat = repository.findByDestinataireIdAndTypeOrderByDateCreationDesc(destinataireId, type);
        } else {
            resultat = repository.findByDestinataireIdOrderByDateCreationDesc(destinataireId);
        }
        return resultat.stream().map(NotificationResponse::from).toList();
    }

    public NotificationResponse trouver(UUID id) {
        return NotificationResponse.from(chercher(id));
    }

    public CompteurResponse compterNonLues(String destinataireId) {
        return new CompteurResponse(destinataireId, repository.countByDestinataireIdAndLue(destinataireId, false));
    }

    @Transactional
    public NotificationResponse changerLecture(UUID id, boolean lue) {
        Notification notification = chercher(id);
        notification.setLue(lue);
        return NotificationResponse.from(notification);
    }

    /** @return le nombre de notifications passées de non lue à lue */
    @Transactional
    public int marquerToutesLues(String destinataireId) {
        return repository.marquerToutesLues(destinataireId);
    }

    @Transactional
    public void supprimer(UUID id) {
        repository.delete(chercher(id));
    }

    private Notification chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable : " + id));
    }
}
