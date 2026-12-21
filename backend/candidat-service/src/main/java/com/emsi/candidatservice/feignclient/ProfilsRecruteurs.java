package com.emsi.candidatservice.feignclient;

import feign.FeignException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Correspondance compte Keycloak -> profil recruteur (mise en cache : la correspondance ne change pas). */
@Component
public class ProfilsRecruteurs {

    private final RecruteurRequest recruteurs;

    public ProfilsRecruteurs(RecruteurRequest recruteurs) {
        this.recruteurs = recruteurs;
    }

    /** @return l'identifiant du profil recruteur, ou null si le compte n'a pas de profil */
    @Cacheable(cacheNames = "recruteursKc", key = "#keycloakId", unless = "#result == null")
    public UUID idParKeycloak(String keycloakId) {
        try {
            return recruteurs.getRecruteurParKeycloak(keycloakId).id();
        } catch (FeignException.NotFound e) {
            return null;
        }
    }
}
