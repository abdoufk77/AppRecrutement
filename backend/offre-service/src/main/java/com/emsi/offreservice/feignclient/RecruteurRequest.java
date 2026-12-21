package com.emsi.offreservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "recruteur-service")
public interface RecruteurRequest {

    @GetMapping("/api/recruteurs/{id}")
    RecruteurDto getRecruteurById(@PathVariable("id") UUID id);

    @GetMapping("/api/recruteurs/keycloak/{keycloakId}")
    RecruteurDto getRecruteurParKeycloak(@PathVariable("keycloakId") String keycloakId);
}
