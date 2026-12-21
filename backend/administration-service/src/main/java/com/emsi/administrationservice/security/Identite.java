package com.emsi.administrationservice.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Identité de l'utilisateur connecté, transmise par la gateway (qui a validé le jeton Keycloak)
 * dans les en-têtes X-User-*. Sans en-tête (appel direct d'un service, tests), l'accès à « /moi » est refusé.
 */
public record Identite(String id, String email, String prenom, String nom) {

    public static Identite depuis(String id, String email, String prenom, String nom) {
        if (id == null || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur non authentifié");
        }
        return new Identite(id, decoder(email), decoder(prenom), decoder(nom));
    }

    private static String decoder(String valeur) {
        return valeur == null ? "" : URLDecoder.decode(valeur, StandardCharsets.UTF_8);
    }
}
