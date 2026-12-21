package com.emsi.notificationservice.controller;

import com.emsi.notificationservice.dto.CompteurResponse;
import com.emsi.notificationservice.dto.NotificationRequest;
import com.emsi.notificationservice.dto.NotificationResponse;
import com.emsi.notificationservice.enums.TypeNotification;
import com.emsi.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.emsi.notificationservice.security.Acces;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<NotificationResponse> creer(@Valid @RequestBody NotificationRequest request) {
        NotificationResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/notifications/" + cree.id())).body(cree);
    }

    @GetMapping
    public List<NotificationResponse> lister(
            @RequestParam(name = "destinataireId") String destinataireId,
            @RequestParam(name = "lue", required = false) Boolean lue,
            @RequestParam(name = "type", required = false) TypeNotification type) {
        verifierDestinataire(destinataireId);
        return service.lister(destinataireId, lue, type);
    }

    @GetMapping("/non-lues/nombre")
    public CompteurResponse compterNonLues(@RequestParam(name = "destinataireId") String destinataireId) {
        verifierDestinataire(destinataireId);
        return service.compterNonLues(destinataireId);
    }

    @GetMapping("/{id}")
    public NotificationResponse trouver(@PathVariable("id") UUID id) {
        verifierNotification(id);
        return service.trouver(id);
    }

    @PatchMapping("/{id}/lue")
    public NotificationResponse marquerLue(@PathVariable("id") UUID id) {
        verifierNotification(id);
        return service.changerLecture(id, true);
    }

    @PatchMapping("/{id}/non-lue")
    public NotificationResponse marquerNonLue(@PathVariable("id") UUID id) {
        verifierNotification(id);
        return service.changerLecture(id, false);
    }

    @PatchMapping("/lues")
    public Map<String, Integer> marquerToutesLues(@RequestParam(name = "destinataireId") String destinataireId) {
        verifierDestinataire(destinataireId);
        return Map.of("marquees", service.marquerToutesLues(destinataireId));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        verifierNotification(id);
        service.supprimer(id);
    }

    /** Une notification n'appartient qu'à son destinataire (identifiant Keycloak) ; l'administrateur et les appels internes passent. */
    private void verifierDestinataire(String destinataireId) {
        Acces acces = Acces.courant();
        if (!acces.toutPermis() && !destinataireId.equals(acces.id())) {
            throw Acces.interdit("Ces notifications ne vous appartiennent pas");
        }
    }

    private void verifierNotification(UUID id) {
        Acces acces = Acces.courant();
        if (!acces.toutPermis()) {
            verifierDestinataire(service.trouver(id).destinataireId());
        }
    }
}
