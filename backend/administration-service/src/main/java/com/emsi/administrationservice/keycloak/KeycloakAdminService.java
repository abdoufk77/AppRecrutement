package com.emsi.administrationservice.keycloak;

import com.emsi.administrationservice.exception.ConflictException;
import com.emsi.administrationservice.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

/**
 * Pilote Keycloak (API d'administration) avec le compte de service « recrutement-admin » :
 * création des comptes recruteur / administrateur, activation et suppression.
 */
@Service
public class KeycloakAdminService {

    private static final List<String> ROLES_METIER = List.of("candidat", "recruteur", "administrateur");

    private final RestClient client;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAdminService(@Value("${keycloak.admin.url:${KEYCLOAK_ADMIN_URL:http://localhost:8080}}") String url,
                                @Value("${keycloak.admin.realm:${KEYCLOAK_REALM:recrutement}}") String realm,
                                @Value("${keycloak.admin.client-id:recrutement-admin}") String clientId,
                                @Value("${keycloak.admin.client-secret:${KEYCLOAK_ADMIN_CLIENT_SECRET:admin-secret-dev}}") String clientSecret) {
        // RestClient.builder() : pas de dépendance au bean RestClient.Builder (absent sans le starter restclient de Boot 4)
        this.client = RestClient.builder().baseUrl(url).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /** Crée le compte (mot de passe temporaire à changer à la première connexion) et lui attribue UN rôle métier. */
    public String creerCompte(String role, String prenom, String nom, String email, String motDePasseTemporaire) {
        if (!ROLES_METIER.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rôle inconnu : " + role);
        }
        return executer(() -> {
            String jeton = jeton();
            Map<String, Object> utilisateur = Map.of(
                    "username", email, "email", email, "firstName", prenom, "lastName", nom,
                    "enabled", true, "emailVerified", true,
                    "credentials", List.of(Map.of("type", "password", "value", motDePasseTemporaire, "temporary", true)));
            ResponseEntity<Void> reponse = client.post().uri("/admin/realms/{r}/users", realm)
                    .headers(h -> h.setBearerAuth(jeton))
                    .contentType(MediaType.APPLICATION_JSON).body(utilisateur)
                    .retrieve().toBodilessEntity();
            String emplacement = reponse.getHeaders().getFirst("Location");
            if (emplacement == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Keycloak n'a pas renvoyé l'identifiant du compte");
            }
            String id = emplacement.substring(emplacement.lastIndexOf('/') + 1);
            // Le rôle par défaut du realm est « candidat » : on le remplace par le rôle voulu.
            for (String r : ROLES_METIER) {
                if (r.equals(role)) {
                    ajouterRole(jeton, id, r);
                } else {
                    retirerRole(jeton, id, r);
                }
            }
            return id;
        });
    }

    /**
     * Compte créé par l'inscription sans rôle métier (rôle par défaut du realm non appliqué) :
     * lui attribue « candidat ». Sans effet s'il a déjà un rôle métier. Renvoie true si le rôle a été ajouté.
     */
    public boolean attribuerRoleCandidatSiAucun(String keycloakId) {
        return executer(() -> {
            String jeton = jeton();
            List<Map<String, Object>> roles = client.get()
                    .uri("/admin/realms/{r}/users/{id}/role-mappings/realm/composite", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .retrieve().body(new ParameterizedTypeReference<>() { });
            boolean aUnRole = roles != null && roles.stream().anyMatch(r -> ROLES_METIER.contains(String.valueOf(r.get("name"))));
            if (aUnRole) {
                return false;
            }
            ajouterRole(jeton, keycloakId, "candidat");
            return true;
        });
    }

    public void changerActivation(String keycloakId, boolean actif) {
        executer(() -> {
            String jeton = jeton();
            client.put().uri("/admin/realms/{r}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of("enabled", actif))
                    .retrieve().toBodilessEntity();
            return null;
        });
    }

    /** Aligne l'e-mail, le prénom et le nom du compte Keycloak sur le profil (la connexion se fait avec l'e-mail). */
    public void mettreAJourIdentite(String keycloakId, String email, String prenom, String nom) {
        executer(() -> {
            String jeton = jeton();
            client.put().uri("/admin/realms/{r}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", email, "firstName", prenom, "lastName", nom, "emailVerified", true))
                    .retrieve().toBodilessEntity();
            return null;
        });
    }

    public void supprimer(String keycloakId) {
        executer(() -> {
            String jeton = jeton();
            client.delete().uri("/admin/realms/{r}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .retrieve().toBodilessEntity();
            return null;
        });
    }

    // ---------------------------------------------------------------------------------------------

    private String jeton() {
        MultiValueMap<String, String> formulaire = new LinkedMultiValueMap<>();
        formulaire.add("grant_type", "client_credentials");
        formulaire.add("client_id", clientId);
        formulaire.add("client_secret", clientSecret);
        Map<String, Object> reponse = client.post().uri("/realms/{r}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(formulaire)
                .retrieve().body(new ParameterizedTypeReference<>() { });
        return String.valueOf(reponse.get("access_token"));
    }

    private Map<String, Object> roleRepresentation(String jeton, String role) {
        return client.get().uri("/admin/realms/{r}/roles/{role}", realm, role)
                .headers(h -> h.setBearerAuth(jeton))
                .retrieve().body(new ParameterizedTypeReference<>() { });
    }

    private void ajouterRole(String jeton, String id, String role) {
        client.post().uri("/admin/realms/{r}/users/{id}/role-mappings/realm", realm, id)
                .headers(h -> h.setBearerAuth(jeton))
                .contentType(MediaType.APPLICATION_JSON).body(List.of(roleRepresentation(jeton, role)))
                .retrieve().toBodilessEntity();
    }

    private void retirerRole(String jeton, String id, String role) {
        client.method(org.springframework.http.HttpMethod.DELETE)
                .uri("/admin/realms/{r}/users/{id}/role-mappings/realm", realm, id)
                .headers(h -> h.setBearerAuth(jeton))
                .contentType(MediaType.APPLICATION_JSON).body(List.of(roleRepresentation(jeton, role)))
                .retrieve().toBodilessEntity();
    }

    /** Traduit les erreurs HTTP de Keycloak en erreurs compréhensibles pour le frontend. */
    private <T> T executer(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (RestClientResponseException e) {
            HttpStatusCode statut = e.getStatusCode();
            if (statut.value() == 409) {
                throw new ConflictException("Un compte Keycloak existe déjà avec cet e-mail");
            }
            if (statut.value() == 404) {
                throw new ResourceNotFoundException("Compte Keycloak introuvable");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Erreur Keycloak (" + statut.value() + ") : " + e.getResponseBodyAsString());
        } catch (org.springframework.web.client.ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Keycloak est injoignable");
        }
    }
}
