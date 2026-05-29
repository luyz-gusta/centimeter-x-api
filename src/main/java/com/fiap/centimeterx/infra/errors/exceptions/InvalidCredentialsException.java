package com.fiap.centimeterx.infra.errors.exceptions;

/**
 * Credenciais inválidas no login ou refresh token inválido/expirado/revogado.
 * Mapeada para HTTP 401. A mensagem é mantida genérica para não revelar se o
 * e-mail existe (Cybersecurity: mensagens de login genéricas).
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Credenciais inválidas.");
    }

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
