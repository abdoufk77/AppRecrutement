package com.emsi.iaservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "offre-service")
public interface OffreRequest {

    @GetMapping("/api/offres/{id}")
    OffreDto getOffreById(@PathVariable("id") UUID id);
}
