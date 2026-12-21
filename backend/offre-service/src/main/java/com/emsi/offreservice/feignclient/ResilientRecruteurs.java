package com.emsi.offreservice.feignclient;

import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import com.emsi.offreservice.exception.ServiceExterneIndisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Couche de résilience autour de RecruteurRequest (TP V6).
 * Retry( CircuitBreaker( Bulkhead( appel Feign ) ) ), le repli étant porté par @Retry.
 * <ul>
 *   <li>lecture tolérante : en cas d'indisponibilité, valeur du cache, sinon objet avec champs d'enrichissement à null ;</li>
 *   <li>lecture stricte : en cas d'indisponibilité, {@link ServiceExterneIndisponibleException} (HTTP 503).</li>
 * </ul>
 * Les autres erreurs (404, 400...) sont propagées telles quelles.
 */
@Service
public class ResilientRecruteurs {

    private static final Logger log = LoggerFactory.getLogger(ResilientRecruteurs.class);
    private static final String CACHE = "recruteurs";

    private final RecruteurRequest recruteurRequest;
    private final CacheManager cacheManager;

    public ResilientRecruteurs(RecruteurRequest recruteurRequest, CacheManager cacheManager) {
        this.recruteurRequest = recruteurRequest;
        this.cacheManager = cacheManager;
    }

    // ========== Lecture tolérante (consultation) : cache ou objet vide ==========

    @Retry(name = "recruteur-service", fallbackMethod = "getRecruteurByIdDeRepli")
    @CircuitBreaker(name = "recruteur-service")
    @Bulkhead(name = "recruteur-service")
    public RecruteurDto getRecruteurByIdTolerant(UUID id) {
        RecruteurDto valeur = recruteurRequest.getRecruteurById(id);
        mettreEnCache(id, valeur);
        return valeur;
    }

    // ========== Lecture stricte (création / validation) : exception 503 ==========

    @Retry(name = "recruteur-service", fallbackMethod = "getRecruteurByIdIndisponible")
    @CircuitBreaker(name = "recruteur-service")
    @Bulkhead(name = "recruteur-service")
    public RecruteurDto getRecruteurByIdStrict(UUID id) {
        RecruteurDto valeur = recruteurRequest.getRecruteurById(id);
        mettreEnCache(id, valeur);
        return valeur;
    }

    // ========== Profil recruteur d'un compte Keycloak (contrôle de propriété) ==========

    @Retry(name = "recruteur-service", fallbackMethod = "parKeycloakIndisponible")
    @CircuitBreaker(name = "recruteur-service")
    @Bulkhead(name = "recruteur-service")
    public RecruteurDto getRecruteurParKeycloakStrict(String keycloakId) {
        RecruteurDto valeur = recruteurRequest.getRecruteurParKeycloak(keycloakId);
        mettreEnCache("kc:" + keycloakId, valeur);
        return valeur;
    }

    private RecruteurDto parKeycloakIndisponible(String keycloakId, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        throw new ServiceExterneIndisponibleException(
                "recruteur-service est momentanément indisponible. Réessayez dans quelques instants.");
    }

    // ========== Replis ==========

    private RecruteurDto getRecruteurByIdDeRepli(UUID id, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        RecruteurDto enCache = lireCache(id);
        log.warn("Recruteur {} indisponible ({}) : {}", id, ex.getClass().getSimpleName(),
                enCache != null ? "valeur du cache" : "champs d'enrichissement à null");
        return enCache != null ? enCache : new RecruteurDto(id, null, null, null, false);
    }

    private RecruteurDto getRecruteurByIdIndisponible(UUID id, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        log.warn("Recruteur {} indisponible ({}) : opération refusée", id, ex.getClass().getSimpleName());
        throw new ServiceExterneIndisponibleException(
                "recruteur-service est momentanément indisponible. Réessayez dans quelques instants.");
    }

    /** Circuit ouvert, erreur de communication Feign (statut -1) ou HTTP 503 distant. Un 404 ou un 400 n'en font pas partie. */
    private boolean estIndisponible(RuntimeException cause) {
        return cause instanceof CallNotPermittedException
                || (cause instanceof FeignException feign && (feign.status() == -1 || feign.status() == 503));
    }

    // ========== Cache ==========

    private void mettreEnCache(Object cle, Object valeur) {
        Cache cache = cacheManager.getCache(CACHE);
        if (cache != null && valeur != null) {
            cache.put(cle, valeur);
        }
    }

    private RecruteurDto lireCache(Object cle) {
        Cache cache = cacheManager.getCache(CACHE);
        return cache != null ? cache.get(cle, RecruteurDto.class) : null;
    }
}
