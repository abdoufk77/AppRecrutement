package com.emsi.recruteurservice.service;

import com.emsi.recruteurservice.dto.RecruteurRequest;
import com.emsi.recruteurservice.dto.RecruteurResponse;
import com.emsi.recruteurservice.dto.RecruteurUpdateRequest;
import com.emsi.recruteurservice.entity.Recruteur;
import com.emsi.recruteurservice.exception.ConflictException;
import com.emsi.recruteurservice.exception.ResourceNotFoundException;
import com.emsi.recruteurservice.repository.RecruteurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RecruteurService {

    private final RecruteurRepository repository;

    public RecruteurService(RecruteurRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public RecruteurResponse creer(RecruteurRequest request) {
        String email = normaliser(request.email());
        if (repository.existsByKeycloakId(request.keycloakId())) {
            throw new ConflictException("Un recruteur existe déjà pour cet identifiant Keycloak");
        }
        if (repository.existsByEmail(email)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        Recruteur recruteur = new Recruteur(request.keycloakId().trim(), request.nom().trim(),
                request.prenom().trim(), email, request.telephone());
        return RecruteurResponse.from(repository.save(recruteur));
    }

    public List<RecruteurResponse> lister(Boolean actif) {
        List<Recruteur> recruteurs = (actif == null) ? repository.findAll() : repository.findByActif(actif);
        return recruteurs.stream().map(RecruteurResponse::from).toList();
    }

    public RecruteurResponse trouver(UUID id) {
        return RecruteurResponse.from(chercher(id));
    }

    public RecruteurResponse trouverParKeycloakId(String keycloakId) {
        return repository.findByKeycloakId(keycloakId)
                .map(RecruteurResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun recruteur pour cet identifiant Keycloak"));
    }

    @Transactional
    public RecruteurResponse modifier(UUID id, RecruteurUpdateRequest request) {
        Recruteur recruteur = chercher(id);
        String email = normaliser(request.email());
        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        recruteur.setNom(request.nom().trim());
        recruteur.setPrenom(request.prenom().trim());
        recruteur.setEmail(email);
        recruteur.setTelephone(request.telephone());
        return RecruteurResponse.from(recruteur);
    }

    @Transactional
    public RecruteurResponse changerActivation(UUID id, boolean actif) {
        Recruteur recruteur = chercher(id);
        recruteur.setActif(actif);
        return RecruteurResponse.from(recruteur);
    }

    @Transactional
    public void supprimer(UUID id) {
        repository.delete(chercher(id));
    }

    private Recruteur chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recruteur introuvable : " + id));
    }

    private String normaliser(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
