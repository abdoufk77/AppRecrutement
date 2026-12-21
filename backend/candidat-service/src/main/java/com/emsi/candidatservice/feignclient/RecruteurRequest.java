package com.emsi.candidatservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "recruteur-service")
public interface RecruteurRequest {

    @GetMapping("/api/recruteurs/keycloak/{keycloakId}")
    RecruteurDto getRecruteurParKeycloak(@PathVariable("keycloakId") String keycloakId);
}
