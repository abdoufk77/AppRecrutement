package com.emsi.iaservice.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

/** Téléchargement du contenu d'un fichier (CV en PDF) depuis stockage-service. */
@FeignClient(name = "stockage-service", contextId = "contenuFichier")
public interface ContenuFichierRequest {

    @GetMapping("/api/fichiers/{id}/contenu")
    byte[] telecharger(@PathVariable("id") UUID id);
}
