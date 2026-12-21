package com.emsi.recruteurservice.controller;

import com.emsi.recruteurservice.dto.RecruteurRequest;
import com.emsi.recruteurservice.dto.RecruteurResponse;
import com.emsi.recruteurservice.dto.RecruteurUpdateRequest;
import com.emsi.recruteurservice.service.RecruteurService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.emsi.recruteurservice.security.Acces;
import com.emsi.recruteurservice.pagination.Pagination;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import com.emsi.recruteurservice.security.Identite;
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
@RequestMapping("/api/recruteurs")
public class RecruteurController {

    private final RecruteurService service;

    public RecruteurController(RecruteurService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<RecruteurResponse> creer(@Valid @RequestBody RecruteurRequest request) {
        RecruteurResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/recruteurs/" + cree.id())).body(cree);
    }

    @GetMapping
    public ResponseEntity<List<RecruteurResponse>> lister(@RequestParam(name = "actif", required = false) Boolean actif,
                                                 @RequestParam(name = "page", required = false) Integer page,
                                                 @RequestParam(name = "taille", required = false) Integer taille) {
        return Pagination.reponse(service.lister(actif,
                Pagination.de(page, taille,
                        org.springframework.data.domain.Sort.by("nom", "prenom").and(org.springframework.data.domain.Sort.by("id")))));
    }

    @GetMapping("/moi")
    public RecruteurResponse moi(@RequestHeader(name = "X-User-Id", required = false) String id,
                      @RequestHeader(name = "X-User-Email", required = false) String email,
                      @RequestHeader(name = "X-User-Prenom", required = false) String prenom,
                      @RequestHeader(name = "X-User-Nom", required = false) String nom) {
        return service.moi(Identite.depuis(id, email, prenom, nom));
    }

    @GetMapping("/{id}")
    public RecruteurResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @GetMapping("/keycloak/{keycloakId}")
    public RecruteurResponse trouverParKeycloakId(@PathVariable("keycloakId") String keycloakId) {
        return service.trouverParKeycloakId(keycloakId);
    }

    @PutMapping("/{id}")
    public RecruteurResponse modifier(@PathVariable("id") UUID id,
                                      @Valid @RequestBody RecruteurUpdateRequest request) {
        verifierProprietaire(id);
        return service.modifier(id, request);
    }

    @PatchMapping("/{id}/activer")
    public RecruteurResponse activer(@PathVariable("id") UUID id) {
        verifierProprietaire(id);
        return service.changerActivation(id, true);
    }

    @PatchMapping("/{id}/desactiver")
    public RecruteurResponse desactiver(@PathVariable("id") UUID id) {
        verifierProprietaire(id);
        return service.changerActivation(id, false);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        verifierProprietaire(id);
        service.supprimer(id);
    }

    /** Un profil recruteur n'est modifiable que par son titulaire ou un administrateur. */
    private void verifierProprietaire(UUID id) {
        Acces acces = Acces.courant();
        if (acces.toutPermis()) {
            return;
        }
        if (!service.trouver(id).keycloakId().equals(acces.id())) {
            throw Acces.interdit("Ce profil recruteur ne vous appartient pas");
        }
    }
}
