package com.emsi.candidatservice.controller;

import com.emsi.candidatservice.dto.CandidatureDetailResponse;
import com.emsi.candidatservice.dto.CandidatureRequest;
import com.emsi.candidatservice.dto.CandidatureResponse;
import com.emsi.candidatservice.dto.ChangementStatutRequest;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.service.CandidatureService;
import com.emsi.candidatservice.vue.CandidatureVueService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/candidatures")
public class CandidatureController {

    private final CandidatureService service;
    private final CandidatureVueService vueService;

    public CandidatureController(CandidatureService service, CandidatureVueService vueService) {
        this.service = service;
        this.vueService = vueService;
    }

    @PostMapping
    public ResponseEntity<CandidatureResponse> postuler(
            @Valid @RequestBody CandidatureRequest request,
            @NotBlank @Size(max = 255) @RequestHeader(name = "idempotencyKey") String idempotencyKey) {
        CandidatureResponse acceptee = service.postuler(request, idempotencyKey);
        // 202 : la demande est acceptée, la saga se poursuit en arrière-plan. Le statut final se lit par GET.
        return ResponseEntity.accepted()
                .location(URI.create("/api/candidatures/" + acceptee.id()))
                .body(acceptee);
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

    /** Lecture CQRS : candidature enrichie (offre, score) servie par la vue candidature_vue, sans appel à offre-service. */
    @GetMapping("/{id}/detail")
    public CandidatureDetailResponse trouverDetail(@PathVariable("id") UUID id) {
        return vueService.detail(id);
    }

    /** Liste enrichie issue de la vue CQRS (mêmes filtres que la liste de base). */
    @GetMapping("/vue")
    public List<CandidatureDetailResponse> listerVue(
            @RequestParam(name = "candidatId", required = false) UUID candidatId,
            @RequestParam(name = "offreId", required = false) UUID offreId,
            @RequestParam(name = "statut", required = false) StatutCandidature statut) {
        return vueService.lister(candidatId, offreId, statut);
    }

    @PatchMapping("/{id}/statut")
    public CandidatureResponse changerStatut(@PathVariable("id") UUID id,
                                             @Valid @RequestBody ChangementStatutRequest request) {
        return service.changerStatut(id, request);
    }

    /** Le candidat retire sa candidature (ANNULEE) : déclenche la compensation de la saga. */
    @PostMapping("/{id}/annulation")
    public CandidatureResponse annuler(@PathVariable("id") UUID id) {
        return service.annuler(id);
    }
}
