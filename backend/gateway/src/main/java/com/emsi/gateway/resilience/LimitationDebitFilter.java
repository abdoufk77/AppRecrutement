package com.emsi.gateway.resilience;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitation de débit (fenêtre fixe, en mémoire, sans Redis) : au-delà du quota, la gateway répond 429 avec
 * Retry-After. La clé est l'utilisateur connecté (sub du jeton) ou, pour un visiteur, son adresse IP
 * (X-Forwarded-For si le trafic passe par nginx). Deux quotas : général, et plus strict pour /api/ia/
 * (analyses et assistant, coûteux en appels Gemini).
 * Limite : le compteur est local à l'instance de la gateway ; avec plusieurs instances, utiliser Redis.
 */
@Component
public class LimitationDebitFilter implements GlobalFilter, Ordered {

    private record Fenetre(long debut, int compte) {
    }

    private static final int MAX_CLES = 20_000;

    private final Map<String, Fenetre> fenetres = new ConcurrentHashMap<>();
    private final int limiteGenerale;
    private final int limiteIa;
    private final long dureeMs;

    public LimitationDebitFilter(
            @Value("${gateway.limite.requetes:300}") int limiteGenerale,
            @Value("${gateway.limite.ia:20}") int limiteIa,
            @Value("${gateway.limite.fenetre-secondes:10}") int fenetreSecondes) {
        this.limiteGenerale = limiteGenerale;
        this.limiteIa = limiteIa;
        this.dureeMs = fenetreSecondes * 1000L;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chaine) {
        String chemin = exchange.getRequest().getPath().value();
        boolean ia = chemin.startsWith("/api/ia/");
        return identifiant(exchange).flatMap(cle -> {
            long retryApres = consommer((ia ? "ia:" : "g:") + cle, ia ? limiteIa : limiteGenerale, ia ? 6 : 1);
            return retryApres == 0 ? chaine.filter(exchange) : refuser(exchange, retryApres);
        });
    }

    private Mono<String> identifiant(ServerWebExchange exchange) {
        return ReactiveSecurityContextHolder.getContext()
                .map(c -> c.getAuthentication())
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(a -> "u:" + ((JwtAuthenticationToken) a).getToken().getSubject())
                .switchIfEmpty(Mono.fromSupplier(() -> "ip:" + adresse(exchange)));
    }

    private String adresse(ServerWebExchange exchange) {
        String transmise = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (transmise != null && !transmise.isBlank()) {
            return transmise.split(",")[0].trim();
        }
        var distante = exchange.getRequest().getRemoteAddress();
        return distante == null ? "inconnue" : distante.getAddress().getHostAddress();
    }

    /**
     * @param multiplicateur nombre de fenêtres de base couvertes par le quota (6 : la limite IA vaut par minute)
     * @return 0 si la requête passe, sinon le nombre de secondes avant la prochaine fenêtre
     */
    private long consommer(String cle, int limite, int multiplicateur) {
        long maintenant = System.currentTimeMillis();
        long duree = dureeMs * multiplicateur;
        if (fenetres.size() > MAX_CLES) {
            fenetres.entrySet().removeIf(e -> maintenant - e.getValue().debut() > duree);
        }
        long[] retry = {0};
        fenetres.compute(cle, (k, f) -> {
            if (f == null || maintenant - f.debut() >= duree) {
                return new Fenetre(maintenant, 1);
            }
            if (f.compte() >= limite) {
                retry[0] = Math.max(1, (f.debut() + duree - maintenant + 999) / 1000);
                return f;
            }
            return new Fenetre(f.debut(), f.compte() + 1);
        });
        return retry[0];
    }

    private Mono<Void> refuser(ServerWebExchange exchange, long retryApres) {
        var reponse = exchange.getResponse();
        reponse.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        reponse.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        reponse.getHeaders().set("Retry-After", String.valueOf(retryApres));
        String corps = "{\"title\":\"Trop de requêtes\",\"status\":429,\"detail\":\"Trop de requêtes : réessayez dans "
                + retryApres + " s.\"}";
        DataBuffer tampon = reponse.bufferFactory().wrap(corps.getBytes(StandardCharsets.UTF_8));
        return reponse.writeWith(Mono.just(tampon));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 5;
    }
}
