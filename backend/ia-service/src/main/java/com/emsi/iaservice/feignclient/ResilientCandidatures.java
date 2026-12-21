package com.emsi.iaservice.feignclient;

import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import com.emsi.iaservice.exception.ServiceExterneIndisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Couche de résilience autour de CandidatureRequest (TP V6).
 * Retry( CircuitBreaker( Bulkhead( appel Feign ) ) ), le repli étant porté par @Retry.
 * <ul>
 *   <li>lecture tolérante : en cas d'indisponibilité, valeur du cache, sinon objet avec champs d'enrichissement à null ;</li>
 *   <li>lecture stricte : en cas d'indisponibilité, {@link ServiceExterneIndisponibleException} (HTTP 503).</li>
 * </ul>
 * Les autres erreurs (404, 400...) sont propagées telles quelles.
 */
@Service
public class ResilientCandidatures {

    private static final Logger log = LoggerFactory.getLogger(ResilientCandidatures.class);
    private static final String CACHE = "candidatures";

    private final CandidatureRequest candidatureRequest;
    private final CacheManager cacheManager;

    public ResilientCandidatures(CandidatureRequest candidatureRequest, CacheManager cacheManager) {
        this.candidatureRequest = candidatureRequest;
        this.cacheManager = cacheManager;
    }

    // ========== Lecture tolérante (consultation) : cache ou objet vide ==========

    @Retry(name = "candidat-service", fallbackMethod = "getCandidatureByIdDeRepli")
    @CircuitBreaker(name = "candidat-service")
    @Bulkhead(name = "candidat-service")
    public CandidatureDto getCandidatureByIdTolerant(UUID id) {
        CandidatureDto valeur = candidatureRequest.getCandidatureById(id);
        mettreEnCache(id, valeur);
        return valeur;
    }

    // ========== Lecture stricte (création / validation) : exception 503 ==========

    @Retry(name = "candidat-service", fallbackMethod = "getCandidatureByIdIndisponible")
    @CircuitBreaker(name = "candidat-service")
    @Bulkhead(name = "candidat-service")
    public CandidatureDto getCandidatureByIdStrict(UUID id) {
        CandidatureDto valeur = candidatureRequest.getCandidatureById(id);
        mettreEnCache(id, valeur);
        return valeur;
    }

    // ========== Replis ==========

    private CandidatureDto getCandidatureByIdDeRepli(UUID id, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        CandidatureDto enCache = lireCache(id);
        log.warn("Candidature {} indisponible ({}) : {}", id, ex.getClass().getSimpleName(),
                enCache != null ? "valeur du cache" : "champs d'enrichissement à null");
        return enCache != null ? enCache : new CandidatureDto(id, null, null, null, null);
    }

    private CandidatureDto getCandidatureByIdIndisponible(UUID id, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        log.warn("Candidature {} indisponible ({}) : opération refusée", id, ex.getClass().getSimpleName());
        throw new ServiceExterneIndisponibleException(
                "candidat-service est momentanément indisponible. Réessayez dans quelques instants.");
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

    private CandidatureDto lireCache(Object cle) {
        Cache cache = cacheManager.getCache(CACHE);
        return cache != null ? cache.get(cle, CandidatureDto.class) : null;
    }
}
