package com.emsi.candidatservice.controller;

import com.emsi.candidatservice.dto.CandidatRequest;
import com.emsi.candidatservice.dto.CandidatResponse;
import com.emsi.candidatservice.dto.CvRequest;
import com.emsi.candidatservice.dto.ProfilCandidatRequest;
import com.emsi.candidatservice.service.CandidatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.emsi.candidatservice.security.Acces;
import com.emsi.candidatservice.security.AccesCandidatures;
import com.emsi.candidatservice.pagination.Pagination;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import com.emsi.candidatservice.security.Identite;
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
@RequestMapping("/api/candidats")
public class CandidatController {

    private final CandidatService service;

    private final AccesCandidatures acces;

    public CandidatController(CandidatService service, AccesCandidatures acces) {
        this.acces = acces;
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CandidatResponse> creer(@Valid @RequestBody CandidatRequest request) {
        CandidatResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/candidats/" + cree.id())).body(cree);
    }

    @GetMapping
    public ResponseEntity<List<CandidatResponse>> lister(@RequestParam(name = "actif", required = false) Boolean actif,
                                                 @RequestParam(name = "page", required = false) Integer page,
                                                 @RequestParam(name = "taille", required = false) Integer taille) {
        // Annuaire des candidats : réservé aux recruteurs et administrateurs ; un candidat ne reçoit que son propre profil.
        Acces acces = Acces.courant();
        if (!acces.toutPermis() && !acces.recruteur()) {
            java.util.List<CandidatResponse> moi = acces.id() == null ? java.util.List.of() : service.listerSeulement(acces.id());
            return ResponseEntity.ok().header("X-Total-Count", String.valueOf(moi.size())).body(moi);
        }
        return Pagination.reponse(service.lister(actif,
                Pagination.de(page, taille,
                        org.springframework.data.domain.Sort.by("nom", "prenom").and(org.springframework.data.domain.Sort.by("id")))));
    }

    @GetMapping("/moi")
    public CandidatResponse moi(@RequestHeader(name = "X-User-Id", required = false) String id,
                      @RequestHeader(name = "X-User-Email", required = false) String email,
                      @RequestHeader(name = "X-User-Prenom", required = false) String prenom,
                      @RequestHeader(name = "X-User-Nom", required = false) String nom) {
        return service.moi(Identite.depuis(id, email, prenom, nom));
    }

    @GetMapping("/{id}")
    public CandidatResponse trouver(@PathVariable("id") UUID id) {
        acces.verifierProfil(id, true);
        return service.trouver(id);
    }

    @GetMapping("/keycloak/{keycloakId}")
    public CandidatResponse trouverParKeycloakId(@PathVariable("keycloakId") String keycloakId) {
        return service.trouverParKeycloakId(keycloakId);
    }

    @PutMapping("/{id}")
    public CandidatResponse modifierProfil(@PathVariable("id") UUID id,
                                           @Valid @RequestBody ProfilCandidatRequest request) {
        acces.verifierProfil(id, false);
        return service.modifierProfil(id, request);
    }

    @PutMapping("/{id}/cv")
    public CandidatResponse definirCv(@PathVariable("id") UUID id, @Valid @RequestBody CvRequest request) {
        acces.verifierProfil(id, false);
        return service.definirCv(id, request);
    }

    @DeleteMapping("/{id}/cv")
    public CandidatResponse retirerCv(@PathVariable("id") UUID id) {
        acces.verifierProfil(id, false);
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
        acces.verifierProfil(id, false);
        service.supprimer(id);
    }
}
