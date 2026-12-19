package com.emsi.candidatservice.controller;

import com.emsi.candidatservice.dto.CandidatRequest;
import com.emsi.candidatservice.dto.CandidatResponse;
import com.emsi.candidatservice.dto.CvRequest;
import com.emsi.candidatservice.dto.ProfilCandidatRequest;
import com.emsi.candidatservice.service.CandidatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/candidats")
public class CandidatController {

    private final CandidatService service;

    public CandidatController(CandidatService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CandidatResponse> creer(@Valid @RequestBody CandidatRequest request) {
        CandidatResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/candidats/" + cree.id())).body(cree);
    }

    @GetMapping
    public List<CandidatResponse> lister(@RequestParam(name = "actif", required = false) Boolean actif) {
        return service.lister(actif);
    }

    @GetMapping("/{id}")
    public CandidatResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @GetMapping("/keycloak/{keycloakId}")
    public CandidatResponse trouverParKeycloakId(@PathVariable("keycloakId") String keycloakId) {
        return service.trouverParKeycloakId(keycloakId);
    }

    @PutMapping("/{id}")
    public CandidatResponse modifierProfil(@PathVariable("id") UUID id,
                                           @Valid @RequestBody ProfilCandidatRequest request) {
        return service.modifierProfil(id, request);
    }

    @PutMapping("/{id}/cv")
    public CandidatResponse definirCv(@PathVariable("id") UUID id, @Valid @RequestBody CvRequest request) {
        return service.definirCv(id, request);
    }

    @DeleteMapping("/{id}/cv")
    public CandidatResponse retirerCv(@PathVariable("id") UUID id) {
        return service.retirerCv(id);
    }

    @PatchMapping("/{id}/activer")
    public CandidatResponse activer(@PathVariable("id") UUID id) {
        return service.changerActivation(id, true);
    }

    @PatchMapping("/{id}/desactiver")
    public CandidatResponse desactiver(@PathVariable("id") UUID id) {
        return service.changerActivation(id, false);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        service.supprimer(id);
    }
}
