package com.emsi.stockageservice.exception;

/** Erreur technique du stockage objet (indisponible, accès refusé, objet absent...). */
public class StockageException extends RuntimeException {

    public StockageException(String message, Throwable cause) {
        super(message, cause);
    }
}
