package com.fiap.centimeterx.infra.errors.exceptions;

/**
 * Regra de negócio violada que resulta em conflito de estado, como tentar
 * iniciar uma sessão de correção quando ainda não há produto GNSS ingerido
 * para a estação-base (contrato: 409 em /sessions).
 * Mapeada para HTTP 409 pelo GlobalExceptionHandler.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
