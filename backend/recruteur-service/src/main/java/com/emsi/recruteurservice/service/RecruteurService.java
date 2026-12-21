package com.emsi.recruteurservice.service;

import com.emsi.recruteurservice.dto.RecruteurRequest;
import com.emsi.recruteurservice.dto.RecruteurResponse;
import com.emsi.recruteurservice.dto.RecruteurUpdateRequest;
import com.emsi.recruteurservice.entity.Recruteur;
import com.emsi.recruteurservice.exception.ConflictException;
import com.emsi.recruteurservice.exception.ResourceNotFoundException;
import com.emsi.recruteurservice.repository.RecruteurRepository;
import com.emsi.recruteurservice.security.Identite;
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
        recruteur.setEntreprise(request.entreprise());
        return RecruteurResponse.from(repository.save(recruteur));
    }

    public org.springframework.data.domain.Page<RecruteurResponse> lister(Boolean actif, org.springframework.data.domain.Pageable pageable) {
        return ((actif == null) ? repository.findAll(pageable) : repository.findByActif(actif, pageable))
                .map(RecruteurResponse::from);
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
        recruteur.setEntreprise(request.entreprise());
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

    /**
     * Profil de l'utilisateur connecté : retrouvé par identifiant Keycloak, sinon par e-mail (profil créé par un
     * administrateur, relié au compte), sinon créé à la première connexion.
     */
    @Transactional
    public RecruteurResponse moi(Identite identite) {
        var existant = repository.findByKeycloakId(identite.id());
        if (existant.isPresent()) {
            return RecruteurResponse.from(existant.get());
        }
        var parEmail = repository.findByEmail(normaliser(identite.email()));
        if (parEmail.isPresent()) {
            parEmail.get().setKeycloakId(identite.id());
            return RecruteurResponse.from(parEmail.get());
        }
        // Compte Keycloak valide (rôle vérifié par la gateway) sans profil : il est créé à partir du jeton.
        String prenom = identite.prenom().isBlank() ? "Recruteur" : identite.prenom().trim();
        String nom = identite.nom().isBlank() ? "-" : identite.nom().trim();
        return RecruteurResponse.from(repository.save(new Recruteur(identite.id(), nom, prenom, normaliser(identite.email()), null)));
    }
}
