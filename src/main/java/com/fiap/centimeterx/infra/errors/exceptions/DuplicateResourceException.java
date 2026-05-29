package com.fiap.centimeterx.infra.errors.exceptions;

/**
 * Conflito por recurso duplicado (ex.: e-mail já cadastrado).
 * Mapeada para HTTP 409 pelo GlobalExceptionHandler.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }

    public static DuplicateResourceException of(String resource, String field, Object value) {
        return new DuplicateResourceException("%s com %s '%s' já cadastrado.".formatted(resource, field, value));
    }
}
