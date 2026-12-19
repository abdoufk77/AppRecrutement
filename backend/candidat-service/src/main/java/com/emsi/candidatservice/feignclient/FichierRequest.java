package com.emsi.candidatservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "stockage-service")
public interface FichierRequest {

    @GetMapping("/api/fichiers/{id}")
    FichierDto getFichierById(@PathVariable("id") UUID id);
}
