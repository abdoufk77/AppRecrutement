package com.emsi.offreservice.controller;

import com.emsi.offreservice.dto.EvenementRequest;
import com.emsi.offreservice.dto.EvenementResponse;
import com.emsi.offreservice.enums.TypeEvenement;
import com.emsi.offreservice.service.EvenementService;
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
@RequestMapping("/api/evenements")
public class EvenementController {

    private final EvenementService service;

    public EvenementController(EvenementService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EvenementResponse> creer(@Valid @RequestBody EvenementRequest request) {
        EvenementResponse cree = service.creer(request);
        return ResponseEntity.created(URI.create("/api/evenements/" + cree.id())).body(cree);
    }

    @GetMapping
    public List<EvenementResponse> lister(
            @RequestParam(name = "type", required = false) TypeEvenement type,
            @RequestParam(name = "aVenir", required = false) Boolean aVenir) {
        return service.lister(type, aVenir);
    }

    @GetMapping("/{id}")
    public EvenementResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}")
    public EvenementResponse modifier(@PathVariable("id") UUID id, @Valid @RequestBody EvenementRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        service.supprimer(id);
    }
}
