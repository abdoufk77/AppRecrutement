package com.emsi.candidatservice.controller;

import com.emsi.candidatservice.dto.CandidatureDetailResponse;
import com.emsi.candidatservice.dto.CandidatureRequest;
import com.emsi.candidatservice.dto.CandidatureResponse;
import com.emsi.candidatservice.dto.ChangementStatutRequest;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.service.CandidatureService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
@RequestMapping("/api/candidatures")
public class CandidatureController {

    private final CandidatureService service;

    public CandidatureController(CandidatureService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CandidatureResponse> postuler(
            @Valid @RequestBody CandidatureRequest request,
            @NotBlank @Size(max = 255) @RequestHeader(name = "idempotencyKey") String idempotencyKey) {
        CandidatureResponse cree = service.postuler(request, idempotencyKey);
        return ResponseEntity.created(URI.create("/api/candidatures/" + cree.id())).body(cree);
    }

    @GetMapping
    public List<CandidatureResponse> lister(
            @RequestParam(name = "candidatId", required = false) UUID candidatId,
            @RequestParam(name = "offreId", required = false) UUID offreId,
            @RequestParam(name = "statut", required = false) StatutCandidature statut) {
        return service.lister(candidatId, offreId, statut);
    }

    @GetMapping("/{id}")
    public CandidatureResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    /** Candidature enrichie avec l'offre et le CV (appels OpenFeign). */
    @GetMapping("/{id}/detail")
    public CandidatureDetailResponse trouverDetail(@PathVariable("id") UUID id) {
        return service.trouverDetail(id);
    }

    @PatchMapping("/{id}/statut")
    public CandidatureResponse changerStatut(@PathVariable("id") UUID id,
                                             @Valid @RequestBody ChangementStatutRequest request) {
        return service.changerStatut(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirer(@PathVariable("id") UUID id) {
        service.retirer(id);
    }
}
