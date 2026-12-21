package com.emsi.offreservice.controller;

import com.emsi.offreservice.dto.OffreDetailResponse;
import com.emsi.offreservice.dto.OffreRequest;
import com.emsi.offreservice.dto.OffreResponse;
import com.emsi.offreservice.dto.OffreUpdateRequest;
import com.emsi.offreservice.enums.StatutOffre;
import com.emsi.offreservice.enums.TypeContrat;
import com.emsi.offreservice.service.OffreService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.emsi.offreservice.pagination.Pagination;
import org.springframework.data.domain.Sort;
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
@RequestMapping("/api/offres")
public class OffreController {

    private final OffreService service;

    public OffreController(OffreService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OffreResponse> creer(@Valid @RequestBody OffreRequest request) {
        OffreResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/offres/" + cree.id())).body(cree);
    }

    @GetMapping
    public ResponseEntity<List<OffreResponse>> lister(
            @RequestParam(name = "statut", required = false) StatutOffre statut,
            @RequestParam(name = "recruteurId", required = false) UUID recruteurId,
            @RequestParam(name = "ville", required = false) String ville,
            @RequestParam(name = "typeContrat", required = false) TypeContrat typeContrat,
            @RequestParam(name = "domaine", required = false) String domaine,
            @RequestParam(name = "ouvertes", required = false) Boolean ouvertes,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "taille", required = false) Integer taille) {
        return Pagination.reponse(service.lister(statut, recruteurId, ville, typeContrat, domaine, ouvertes, q,
                Pagination.de(page, taille, Sort.by(Sort.Direction.DESC, "datePublication").and(Sort.by("id")))));
    }

    @GetMapping("/{id}")
    public OffreResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @GetMapping("/{id}/detail")
    public OffreDetailResponse trouverDetail(@PathVariable("id") UUID id) {
        return service.trouverDetail(id);
    }

    @PutMapping("/{id}")
    public OffreResponse modifier(@PathVariable("id") UUID id, @Valid @RequestBody OffreUpdateRequest request) {
        return service.modifier(id, request);
    }

    @PatchMapping("/{id}/publier")
    public OffreResponse publier(@PathVariable("id") UUID id) {
        return service.publier(id);
    }

    @PatchMapping("/{id}/archiver")
    public OffreResponse archiver(@PathVariable("id") UUID id) {
        return service.archiver(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        service.supprimer(id);
    }
}
