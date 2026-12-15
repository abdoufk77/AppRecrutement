package com.emsi.administrationservice.service;

import com.emsi.administrationservice.dto.AdministrateurRequest;
import com.emsi.administrationservice.dto.AdministrateurResponse;
import com.emsi.administrationservice.dto.AdministrateurUpdateRequest;
import com.emsi.administrationservice.entity.Administrateur;
import com.emsi.administrationservice.exception.ConflictException;
import com.emsi.administrationservice.exception.ResourceNotFoundException;
import com.emsi.administrationservice.repository.AdministrateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AdministrateurService {

    private final AdministrateurRepository repository;

    public AdministrateurService(AdministrateurRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AdministrateurResponse creer(AdministrateurRequest request) {
        String email = normaliser(request.email());
        if (repository.existsByKeycloakId(request.keycloakId())) {
            throw new ConflictException("Un administrateur existe déjà pour cet identifiant Keycloak");
        }
        if (repository.existsByEmail(email)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        Administrateur administrateur = new Administrateur(request.keycloakId().trim(), request.nom().trim(),
                request.prenom().trim(), email, request.telephone());
        return AdministrateurResponse.from(repository.save(administrateur));
    }

    public List<AdministrateurResponse> lister(Boolean actif) {
        List<Administrateur> administrateurs = (actif == null) ? repository.findAll() : repository.findByActif(actif);
        return administrateurs.stream().map(AdministrateurResponse::from).toList();
    }

    public AdministrateurResponse trouver(UUID id) {
        return AdministrateurResponse.from(chercher(id));
    }

    public AdministrateurResponse trouverParKeycloakId(String keycloakId) {
        return repository.findByKeycloakId(keycloakId)
                .map(AdministrateurResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun administrateur pour cet identifiant Keycloak"));
    }

    @Transactional
    public AdministrateurResponse modifier(UUID id, AdministrateurUpdateRequest request) {
        Administrateur administrateur = chercher(id);
        String email = normaliser(request.email());
        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        administrateur.setNom(request.nom().trim());
        administrateur.setPrenom(request.prenom().trim());
        administrateur.setEmail(email);
        administrateur.setTelephone(request.telephone());
        return AdministrateurResponse.from(administrateur);
    }

    @Transactional
    public AdministrateurResponse changerActivation(UUID id, boolean actif) {
        Administrateur administrateur = chercher(id);
        administrateur.setActif(actif);
        return AdministrateurResponse.from(administrateur);
    }

    @Transactional
    public void supprimer(UUID id) {
        repository.delete(chercher(id));
    }

    private Administrateur chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Administrateur introuvable : " + id));
    }

    private String normaliser(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
