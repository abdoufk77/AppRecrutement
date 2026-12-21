package com.emsi.offreservice.controller;

import com.emsi.offreservice.entity.InscriptionEvenement;
import com.emsi.offreservice.exception.ResourceNotFoundException;
import com.emsi.offreservice.repository.EvenementRepository;
import com.emsi.offreservice.repository.InscriptionEvenementRepository;
import com.emsi.offreservice.security.Acces;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Inscriptions de l'utilisateur connecté aux événements (stockées en base, donc suivies d'un appareil à l'autre). */
@RestController
@RequestMapping("/api/inscriptions")
public class InscriptionEvenementController {

    private final InscriptionEvenementRepository inscriptions;
    private final EvenementRepository evenements;

    public InscriptionEvenementController(InscriptionEvenementRepository inscriptions, EvenementRepository evenements) {
        this.inscriptions = inscriptions;
        this.evenements = evenements;
    }

    private String utilisateur() {
        Acces acces = Acces.courant().exigerConnecte();
        if (acces.id() == null) {
            throw Acces.interdit("Une inscription est liée à un compte connecté");
        }
        return acces.id();
    }

    /** Identifiants des événements auxquels je suis inscrit. */
    @GetMapping("/moi")
    public List<UUID> mesInscriptions() {
        return inscriptions.findByUtilisateurId(utilisateur()).stream().map(InscriptionEvenement::getEvenementId).toList();
    }

    /** Idempotent : s'inscrire deux fois ne crée qu'une inscription. */
    @PutMapping("/{evenementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sInscrire(@PathVariable("evenementId") UUID evenementId) {
        String id = utilisateur();
        if (!evenements.existsById(evenementId)) {
            throw new ResourceNotFoundException("Événement introuvable : " + evenementId);
        }
        if (!inscriptions.existsByEvenementIdAndUtilisateurId(evenementId, id)) {
            inscriptions.save(new InscriptionEvenement(evenementId, id));
        }
    }

    @DeleteMapping("/{evenementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void seDesinscrire(@PathVariable("evenementId") UUID evenementId) {
        inscriptions.deleteByEvenementIdAndUtilisateurId(evenementId, utilisateur());
    }
}
