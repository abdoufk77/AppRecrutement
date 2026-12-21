package com.emsi.gateway.resilience;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Réponse de repli du circuit breaker de la gateway : 503 lisible par le frontend (champ detail). */
@RestController
public class FallbackController {

    @RequestMapping("/fallback/indisponible")
    public ResponseEntity<ProblemDetail> indisponible() {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Ce service est momentanément indisponible. Réessayez dans quelques instants.");
        probleme.setTitle("Service indisponible");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(probleme);
    }
}
