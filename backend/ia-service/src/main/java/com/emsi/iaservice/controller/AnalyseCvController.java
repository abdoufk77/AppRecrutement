package com.emsi.iaservice.controller;

import com.emsi.iaservice.dto.AnalyseRequest;
import com.emsi.iaservice.dto.AnalyseResponse;
import com.emsi.iaservice.dto.EchecAnalyseRequest;
import com.emsi.iaservice.dto.ResultatAnalyseRequest;
import com.emsi.iaservice.enums.StatutAnalyse;
import com.emsi.iaservice.service.AnalyseCvService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/ia/analyses")
public class AnalyseCvController {

    private final AnalyseCvService service;

    public AnalyseCvController(AnalyseCvService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AnalyseResponse> demander(@Valid @RequestBody AnalyseRequest request) {
        AnalyseResponse creee = service.demander(request);
        return ResponseEntity.created(URI.create("/api/ia/analyses/" + creee.id())).body(creee);
    }

    @GetMapping
    public List<AnalyseResponse> lister(
            @RequestParam(name = "candidatureId", required = false) UUID candidatureId,
            @RequestParam(name = "statut", required = false) StatutAnalyse statut) {
        return service.lister(candidatureId, statut);
    }

    @GetMapping("/{id}")
    public AnalyseResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @PostMapping("/{id}/demarrer")
    public AnalyseResponse demarrer(@PathVariable("id") UUID id) {
        return service.demarrer(id);
    }

    @PutMapping("/{id}/resultat")
    public AnalyseResponse enregistrerResultat(@PathVariable("id") UUID id,
                                               @Valid @RequestBody ResultatAnalyseRequest resultat) {
        return service.enregistrerResultat(id, resultat);
    }

    @PostMapping("/{id}/echec")
    public AnalyseResponse marquerEchec(@PathVariable("id") UUID id,
                                        @Valid @RequestBody(required = false) EchecAnalyseRequest request) {
        return service.marquerEchec(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        service.supprimer(id);
    }
}
