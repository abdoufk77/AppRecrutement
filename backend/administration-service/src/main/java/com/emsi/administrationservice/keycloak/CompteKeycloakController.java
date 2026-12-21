package com.emsi.administrationservice.keycloak;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Comptes d'authentification (Keycloak). Le profil métier (recruteur, administrateur) est ensuite créé
 * dans son propre service avec l'identifiant renvoyé ici.
 */
@RestController
@RequestMapping("/api/admin/comptes")
public class CompteKeycloakController {

    private final KeycloakAdminService keycloak;

    public CompteKeycloakController(KeycloakAdminService keycloak) {
        this.keycloak = keycloak;
    }

    public record CompteRequest(
            @NotBlank @Pattern(regexp = "candidat|recruteur|administrateur") String role,
            @NotBlank @Size(max = 100) String prenom,
            @NotBlank @Size(max = 100) String nom,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100) String motDePasseTemporaire) {
    }

    public record CompteResponse(String keycloakId) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompteResponse creer(@Valid @RequestBody CompteRequest requete) {
        String id = keycloak.creerCompte(requete.role(), requete.prenom().trim(), requete.nom().trim(),
                requete.email().trim().toLowerCase(), requete.motDePasseTemporaire());
        return new CompteResponse(id);
    }

    /** Appelé par le frontend quand un compte fraîchement inscrit n'a aucun rôle : lui donne « candidat ». */
    @PostMapping("/moi/role-initial")
    public RoleInitialResponse roleInitial(@RequestHeader(value = "X-User-Id", required = false) String utilisateurId) {
        if (utilisateurId == null || utilisateurId.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur non identifié");
        }
        return new RoleInitialResponse(keycloak.attribuerRoleCandidatSiAucun(utilisateurId));
    }

    public record RoleInitialResponse(boolean attribue) {
    }

    public record IdentiteRequest(
            @NotBlank @Size(max = 100) String prenom,
            @NotBlank @Size(max = 100) String nom,
            @NotBlank @Email @Size(max = 255) String email) {
    }

    /** Un utilisateur met à jour sa propre identité (e-mail, nom) dans Keycloak. */
    @PutMapping("/moi/identite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void identiteMoi(@RequestHeader(value = "X-User-Id", required = false) String utilisateurId,
                            @Valid @RequestBody IdentiteRequest requete) {
        if (utilisateurId == null || utilisateurId.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur non identifié");
        }
        keycloak.mettreAJourIdentite(utilisateurId, requete.email().trim().toLowerCase(), requete.prenom().trim(), requete.nom().trim());
    }

    /** Un administrateur met à jour l'identité d'un autre compte. */
    @PutMapping("/{keycloakId}/identite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void identite(@PathVariable("keycloakId") String keycloakId, @Valid @RequestBody IdentiteRequest requete) {
        keycloak.mettreAJourIdentite(keycloakId, requete.email().trim().toLowerCase(), requete.prenom().trim(), requete.nom().trim());
    }

    @PatchMapping("/{keycloakId}/activation")
    public void activation(@PathVariable("keycloakId") String keycloakId, @RequestParam("actif") boolean actif) {
        keycloak.changerActivation(keycloakId, actif);
    }

    @DeleteMapping("/{keycloakId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("keycloakId") String keycloakId) {
        keycloak.supprimer(keycloakId);
    }
}
