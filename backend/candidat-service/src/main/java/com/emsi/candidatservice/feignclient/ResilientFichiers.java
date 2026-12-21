package com.emsi.candidatservice.feignclient;

import feign.FeignException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import com.emsi.candidatservice.exception.ServiceExterneIndisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Couche de résilience autour de FichierRequest (TP V6).
 * Retry( CircuitBreaker( Bulkhead( appel Feign ) ) ), le repli étant porté par @Retry.
 * <ul>
 *   <li>lecture tolérante : en cas d'indisponibilité, valeur du cache, sinon objet avec champs d'enrichissement à null ;</li>
 *   <li>lecture stricte : en cas d'indisponibilité, {@link ServiceExterneIndisponibleException} (HTTP 503).</li>
 * </ul>
 * Les autres erreurs (404, 400...) sont propagées telles quelles.
 */
@Service
public class ResilientFichiers {

    private static final Logger log = LoggerFactory.getLogger(ResilientFichiers.class);
    private static final String CACHE = "fichiers";

    private final FichierRequest fichierRequest;
    private final CacheManager cacheManager;

    public ResilientFichiers(FichierRequest fichierRequest, CacheManager cacheManager) {
        this.fichierRequest = fichierRequest;
        this.cacheManager = cacheManager;
    }

    // ========== Lecture tolérante (consultation) : cache ou objet vide ==========

    @Retry(name = "stockage-service", fallbackMethod = "getFichierByIdDeRepli")
    @CircuitBreaker(name = "stockage-service")
    @Bulkhead(name = "stockage-service")
    public FichierDto getFichierByIdTolerant(UUID id) {
        FichierDto valeur = fichierRequest.getFichierById(id);
        mettreEnCache(id, valeur);
        return valeur;
    }

    // ========== Lecture stricte (création / validation) : exception 503 ==========

    @Retry(name = "stockage-service", fallbackMethod = "getFichierByIdIndisponible")
    @CircuitBreaker(name = "stockage-service")
    @Bulkhead(name = "stockage-service")
    public FichierDto getFichierByIdStrict(UUID id) {
        FichierDto valeur = fichierRequest.getFichierById(id);
        mettreEnCache(id, valeur);
        return valeur;
    }

    // ========== Replis ==========

    private FichierDto getFichierByIdDeRepli(UUID id, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        FichierDto enCache = lireCache(id);
        log.warn("Fichier {} indisponible ({}) : {}", id, ex.getClass().getSimpleName(),
                enCache != null ? "valeur du cache" : "champs d'enrichissement à null");
        return enCache != null ? enCache : new FichierDto(id, null, null, null, 0, null);
    }

    private FichierDto getFichierByIdIndisponible(UUID id, RuntimeException ex) {
        if (!estIndisponible(ex)) {
            throw ex;
        }
        log.warn("Fichier {} indisponible ({}) : opération refusée", id, ex.getClass().getSimpleName());
        throw new ServiceExterneIndisponibleException(
                "stockage-service est momentanément indisponible. Réessayez dans quelques instants.");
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

    private FichierDto lireCache(Object cle) {
        Cache cache = cacheManager.getCache(CACHE);
        return cache != null ? cache.get(cle, FichierDto.class) : null;
    }
}
