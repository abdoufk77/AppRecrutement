package com.emsi.candidatservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

/** Appel direct à offre-service découvert par Eureka (sans passer par la gateway). */
@FeignClient(name = "offre-service")
public interface OffreRequest {

    @GetMapping("/api/offres/{id}")
    OffreDto getOffreById(@PathVariable("id") UUID id);
}
