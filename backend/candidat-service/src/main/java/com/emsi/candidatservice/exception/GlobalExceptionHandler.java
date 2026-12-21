package com.emsi.candidatservice.exception;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> introuvable(ResourceNotFoundException ex) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> conflit(ConflictException ex) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<ProblemDetail> requeteInvalide(RequeteInvalideException ex) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> integrite(DataIntegrityViolationException ex) {
        return reponse(HttpStatus.CONFLICT, "Violation d'une contrainte d'intégrité (valeur déjà existante ?)");
    }

    /** JSON illisible ou valeur d'énumération inconnue dans le corps de la requête. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> corpsIllisible(HttpMessageNotReadableException ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Corps de requête invalide ou valeur non reconnue");
    }

    /** Paramètre d'URL invalide (UUID mal formé, valeur d'énumération inconnue). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> parametreInvalide(MethodArgumentTypeMismatchException ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + ex.getName());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException ex) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> erreurs.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Données invalides");
        pd.setProperty("erreurs", erreurs);
        return ResponseEntity.badRequest().body(pd);
    }

    // ---- Appels OpenFeign vers les autres services ----

    /** Repli strict de la résilience : service distant indisponible (circuit ouvert, délai dépassé, 503). */
    @ExceptionHandler(ServiceExterneIndisponibleException.class)
    public ResponseEntity<ProblemDetail> serviceExterneIndisponible(ServiceExterneIndisponibleException ex) {
        return reponse(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    /** Le service distant répond 404 : la ressource référencée n'existe pas. */
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<ProblemDetail> externeIntrouvable(FeignException.NotFound ex) {
        return reponse(HttpStatus.NOT_FOUND, "Ressource externe introuvable");
    }

    /** Autres échecs d'appel : communication impossible (-1), service indisponible (503), autre erreur HTTP (502). */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ProblemDetail> feign(FeignException ex) {
        log.warn("Appel Feign en échec : {} status={} cause={}",
                ex.getClass().getSimpleName(), ex.status(), String.valueOf(ex.getCause()));
        if (ex.status() == -1) {
            return reponse(HttpStatus.SERVICE_UNAVAILABLE, "Échec de communication avec un service");
        }
        if (ex.status() == 503) {
            return reponse(HttpStatus.SERVICE_UNAVAILABLE, "Service ou instance indisponible");
        }
        return reponse(HttpStatus.BAD_GATEWAY, "Erreur HTTP du service distant : " + ex.status());
    }

    private ResponseEntity<ProblemDetail> reponse(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
