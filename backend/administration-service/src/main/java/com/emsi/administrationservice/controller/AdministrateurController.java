package com.emsi.administrationservice.controller;

import com.emsi.administrationservice.dto.AdministrateurRequest;
import com.emsi.administrationservice.dto.AdministrateurResponse;
import com.emsi.administrationservice.dto.AdministrateurUpdateRequest;
import com.emsi.administrationservice.service.AdministrateurService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import com.emsi.administrationservice.security.Identite;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/administrateurs")
public class AdministrateurController {

    private final AdministrateurService service;

    public AdministrateurController(AdministrateurService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AdministrateurResponse> creer(@Valid @RequestBody AdministrateurRequest request) {
        AdministrateurResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/admin/administrateurs/" + cree.id())).body(cree);
    }

    @GetMapping
    public List<AdministrateurResponse> lister(@RequestParam(name = "actif", required = false) Boolean actif) {
        return service.lister(actif);
    }

    @GetMapping("/moi")
    public AdministrateurResponse moi(@RequestHeader(name = "X-User-Id", required = false) String id,
                      @RequestHeader(name = "X-User-Email", required = false) String email,
                      @RequestHeader(name = "X-User-Prenom", required = false) String prenom,
                      @RequestHeader(name = "X-User-Nom", required = false) String nom) {
        return service.moi(Identite.depuis(id, email, prenom, nom));
    }

    @GetMapping("/{id}")
    public AdministrateurResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @GetMapping("/keycloak/{keycloakId}")
    public AdministrateurResponse trouverParKeycloakId(@PathVariable("keycloakId") String keycloakId) {
        return service.trouverParKeycloakId(keycloakId);
    }

    @PutMapping("/{id}")
    public AdministrateurResponse modifier(@PathVariable("id") UUID id,
                                      @Valid @RequestBody AdministrateurUpdateRequest request) {
        return service.modifier(id, request);
    }

    @PatchMapping("/{id}/activer")
    public AdministrateurResponse activer(@PathVariable("id") UUID id) {
        return service.changerActivation(id, true);
    }

    @PatchMapping("/{id}/desactiver")
    public AdministrateurResponse desactiver(@PathVariable("id") UUID id) {
        return service.changerActivation(id, false);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        service.supprimer(id);
    }
}
