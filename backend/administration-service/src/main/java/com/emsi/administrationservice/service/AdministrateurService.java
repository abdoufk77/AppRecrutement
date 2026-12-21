package com.emsi.administrationservice.service;

import com.emsi.administrationservice.dto.AdministrateurRequest;
import com.emsi.administrationservice.dto.AdministrateurResponse;
import com.emsi.administrationservice.dto.AdministrateurUpdateRequest;
import com.emsi.administrationservice.entity.Administrateur;
import com.emsi.administrationservice.exception.ConflictException;
import com.emsi.administrationservice.exception.ResourceNotFoundException;
import com.emsi.administrationservice.repository.AdministrateurRepository;
import com.emsi.administrationservice.security.Identite;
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

    /**
     * Profil de l'utilisateur connecté : retrouvé par identifiant Keycloak, sinon par e-mail (profil créé par un
     * administrateur, relié au compte), sinon créé à la première connexion.
     */
    @Transactional
    public AdministrateurResponse moi(Identite identite) {
        var existant = repository.findByKeycloakId(identite.id());
        if (existant.isPresent()) {
            return AdministrateurResponse.from(existant.get());
        }
        var parEmail = repository.findByEmail(normaliser(identite.email()));
        if (parEmail.isPresent()) {
            parEmail.get().setKeycloakId(identite.id());
            return AdministrateurResponse.from(parEmail.get());
        }
        // Compte Keycloak valide (rôle vérifié par la gateway) sans profil : il est créé à partir du jeton.
        String prenom = identite.prenom().isBlank() ? "Administrateur" : identite.prenom().trim();
        String nom = identite.nom().isBlank() ? "-" : identite.nom().trim();
        return AdministrateurResponse.from(repository.save(new Administrateur(identite.id(), nom, prenom, normaliser(identite.email()), null)));
    }
}
