package com.emsi.gateway.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * La gateway est le seul point d'entrée : elle valide le jeton JWT émis par Keycloak et applique les règles
 * d'accès par rôle. Les microservices, joignables uniquement sur le réseau interne, font confiance à la gateway
 * (ils reçoivent l'identité dans les en-têtes X-User-*, voir {@link IdentiteFilter}).
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    static final String CANDIDAT = "candidat";
    static final String RECRUTEUR = "recruteur";
    static final String ADMIN = "administrateur";

    @Bean
    SecurityWebFilterChain filtres(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(a -> a
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .pathMatchers("/fallback/**").permitAll()

                        // Inscriptions aux événements : tout utilisateur connecté, pour son propre compte
                        .pathMatchers("/api/inscriptions/**").authenticated()

                        // Consultation publique des offres et événements (visiteurs non connectés)
                        .pathMatchers(HttpMethod.GET, "/api/offres/**", "/api/evenements/**").permitAll()
                        .pathMatchers("/api/offres/**", "/api/evenements/**").hasAnyRole(RECRUTEUR, ADMIN)

                        // « /moi » : le profil est créé/relié pour le rôle correspondant uniquement
                        .pathMatchers(HttpMethod.GET, "/api/candidats/moi").hasRole(CANDIDAT)
                        .pathMatchers(HttpMethod.GET, "/api/recruteurs/moi").hasRole(RECRUTEUR)
                        .pathMatchers(HttpMethod.GET, "/api/admin/administrateurs/moi").hasRole(ADMIN)

                        // La liste des administrateurs (destinataires des messages de contact) est lisible par tout utilisateur connecté
                        .pathMatchers(HttpMethod.GET, "/api/admin/administrateurs").authenticated()

                        // Compte sans rôle (inscription) : tout utilisateur connecté peut recevoir le rôle « candidat »
                        .pathMatchers(HttpMethod.POST, "/api/admin/comptes/moi/role-initial").authenticated()
                        .pathMatchers(HttpMethod.PUT, "/api/admin/comptes/moi/identite").authenticated()
                        // Administration : réservée aux administrateurs (comptes Keycloak, administrateurs)
                        .pathMatchers("/api/admin/**").hasRole(ADMIN)

                        // Candidatures : le candidat dépose et retire, le recruteur fait avancer le statut
                        .pathMatchers(HttpMethod.POST, "/api/candidatures").hasRole(CANDIDAT)
                        .pathMatchers(HttpMethod.POST, "/api/candidatures/*/annulation").hasRole(CANDIDAT)
                        .pathMatchers(HttpMethod.PATCH, "/api/candidatures/*/statut").hasAnyRole(RECRUTEUR, ADMIN)
                        .pathMatchers(HttpMethod.GET, "/api/candidatures/**").authenticated()

                        // Profils
                        .pathMatchers(HttpMethod.GET, "/api/candidats/**", "/api/recruteurs/**").authenticated()
                        .pathMatchers(HttpMethod.POST, "/api/candidats", "/api/recruteurs").hasRole(ADMIN)
                        .pathMatchers("/api/candidats/**").hasAnyRole(CANDIDAT, ADMIN)
                        .pathMatchers("/api/recruteurs/**").hasAnyRole(RECRUTEUR, ADMIN)

                        // Analyse de CV (le moteur IA est simulé par un recruteur ou un administrateur)
                        .pathMatchers(HttpMethod.POST, "/api/ia/assistant").hasAnyRole(CANDIDAT, RECRUTEUR, ADMIN)
                        .pathMatchers("/api/ia/**").hasAnyRole(RECRUTEUR, ADMIN)

                        // Notifications et fichiers : tout utilisateur connecté
                        .pathMatchers("/api/notifications/**", "/api/fichiers/**").authenticated()

                        .anyExchange().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(convertisseur())))
                .build();
    }

    /** Transforme les rôles de realm Keycloak (claim realm_access.roles) en autorités ROLE_xxx. */
    private Converter<Jwt, Mono<AbstractAuthenticationToken>> convertisseur() {
        JwtAuthenticationConverter delegue = new JwtAuthenticationConverter();
        delegue.setJwtGrantedAuthoritiesConverter(SecurityConfig::autorites);
        return new ReactiveJwtAuthenticationConverterAdapter(delegue);
    }

    static Collection<GrantedAuthority> autorites(Jwt jwt) {
        return roles(jwt).stream()
                .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
    }

    @SuppressWarnings("unchecked")
    static List<String> roles(Jwt jwt) {
        Object acces = jwt.getClaim("realm_access");
        if (acces instanceof Map<?, ?> m && m.get("roles") instanceof Collection<?> c) {
            return c.stream().map(String::valueOf).toList();
        }
        return List.of();
    }
}
