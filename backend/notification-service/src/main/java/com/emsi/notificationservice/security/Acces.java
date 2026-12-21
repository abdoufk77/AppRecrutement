package com.emsi.notificationservice.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Qui appelle ? Le gateway valide le jeton Keycloak puis transmet X-Via-Gateway et X-User-Id / X-User-Roles
 * (les mêmes en-têtes envoyés par un client sont supprimés).
 * <ul>
 *   <li>sans X-Via-Gateway : appel interne (OpenFeign, Kafka, tâches planifiées, tests directs) : accès de confiance ;</li>
 *   <li>avec X-Via-Gateway sans X-User-Id : visiteur anonyme ;</li>
 *   <li>avec X-User-Id : utilisateur connecté et ses rôles.</li>
 * </ul>
 * Limite connue : si le port d'un microservice est joignable directement, ces en-têtes peuvent être forgés ;
 * en déploiement, seul le gateway doit être exposé.
 */
public final class Acces {

    private final boolean interne;
    private final String id;
    private final Set<String> roles;

    private Acces(boolean interne, String id, Set<String> roles) {
        this.interne = interne;
        this.id = id;
        this.roles = roles;
    }

    public static Acces courant() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributs)) {
            return new Acces(true, null, Set.of());
        }
        HttpServletRequest requete = attributs.getRequest();
        if (requete.getHeader("X-Via-Gateway") == null) {
            return new Acces(true, null, Set.of());
        }
        String id = requete.getHeader("X-User-Id");
        String roles = requete.getHeader("X-User-Roles");
        Set<String> ensemble = roles == null || roles.isBlank() ? Set.of()
                : Arrays.stream(roles.split(",")).map(String::trim).filter(r -> !r.isEmpty()).collect(Collectors.toSet());
        return new Acces(false, id == null || id.isBlank() ? null : id, ensemble);
    }

    public boolean interne() {
        return interne;
    }

    public String id() {
        return id;
    }

    public boolean anonyme() {
        return !interne && id == null;
    }

    public boolean admin() {
        return roles.contains("administrateur");
    }

    public boolean recruteur() {
        return roles.contains("recruteur");
    }

    public boolean candidat() {
        return roles.contains("candidat");
    }

    /** Interne ou administrateur : aucune restriction de propriété. */
    public boolean toutPermis() {
        return interne || admin();
    }

    public Acces exigerConnecte() {
        if (!interne && id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentification requise");
        }
        return this;
    }

    public static ResponseStatusException interdit(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
