package com.emsi.gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Transmet l'identité vérifiée aux microservices dans des en-têtes X-User-*.
 * Les en-têtes de même nom envoyés par le client sont d'abord supprimés (ils ne sont jamais crus).
 * Les valeurs textuelles sont encodées en URL (accents) : les services les décodent.
 */
@Component
public class IdentiteFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chaine) {
        return ReactiveSecurityContextHolder.getContext()
                .map(contexte -> contexte.getAuthentication())
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(a -> ((JwtAuthenticationToken) a).getToken())
                .map(jwt -> avecIdentite(exchange, jwt))
                .defaultIfEmpty(sansIdentite(exchange))
                .flatMap(chaine::filter);
    }

    private ServerWebExchange sansIdentite(ServerWebExchange exchange) {
        return exchange.mutate().request(r -> r.headers(h -> {
            h.set("X-Via-Gateway", "1");
            h.remove("X-User-Id");
            h.remove("X-User-Email");
            h.remove("X-User-Prenom");
            h.remove("X-User-Nom");
            h.remove("X-User-Roles");
        })).build();
    }

    private ServerWebExchange avecIdentite(ServerWebExchange exchange, Jwt jwt) {
        return exchange.mutate().request(r -> r.headers(h -> {
            h.set("X-Via-Gateway", "1");
            h.set("X-User-Id", jwt.getSubject());
            h.set("X-User-Email", encoder(jwt.getClaimAsString("email")));
            h.set("X-User-Prenom", encoder(jwt.getClaimAsString("given_name")));
            h.set("X-User-Nom", encoder(jwt.getClaimAsString("family_name")));
            h.set("X-User-Roles", String.join(",", SecurityConfig.roles(jwt)));
        })).build();
    }

    private String encoder(String valeur) {
        return valeur == null ? "" : URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
