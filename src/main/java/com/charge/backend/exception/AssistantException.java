package com.charge.backend.exception;

import org.springframework.http.HttpStatus;

/** Erreur « propre » de l'assistant IA (clé absente, quota, limite de débit…), affichable telle quelle. */
public class AssistantException extends RuntimeException {

    private final HttpStatus status;

    public AssistantException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
