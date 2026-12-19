package com.emsi.iaservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "candidat-service")
public interface CandidatureRequest {

    @GetMapping("/api/candidatures/{id}")
    CandidatureDto getCandidatureById(@PathVariable("id") UUID id);
}
