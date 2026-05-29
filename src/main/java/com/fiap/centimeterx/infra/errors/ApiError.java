package com.fiap.centimeterx.infra.errors;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Corpo padrão de erro, exatamente no formato definido pelo contrato da API:
 * {@code timestamp, status, error, message, path, fieldErrors}.
 *
 * Nunca inclui stack trace nem detalhes internos (Cybersecurity: não vazar
 * informação). O campo {@code fieldErrors} só aparece em erros de validação.
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
