package com.fiap.centimeterx.infra.errors.exceptions;

/**
 * Recurso inexistente ou que não pertence ao usuário do token.
 * Mapeada para HTTP 404 pelo GlobalExceptionHandler. Para recursos de outro
 * usuário usa-se 404 (não 403) para não vazar a existência do recurso.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, Object id) {
        return new ResourceNotFoundException(
                "Não foi possível encontrar %s para o identificador %s".formatted(resource, id));
    }
}
