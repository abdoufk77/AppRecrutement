package com.emsi.candidatservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Un service distant nécessaire à l'opération est indisponible : réponse HTTP 503. */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class ServiceExterneIndisponibleException extends RuntimeException {
    public ServiceExterneIndisponibleException(String message) {
        super(message);
    }
}
