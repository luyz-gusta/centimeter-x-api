package com.fiap.centimeterx.infra.errors.exceptions;

/**
 * Upload inválido (foto ausente, tipo não suportado, ou conteúdo que não bate com
 * os magic bytes de imagem). Mapeada para HTTP 400 pelo GlobalExceptionHandler.
 */
public class InvalidUploadException extends RuntimeException {

    public InvalidUploadException(String message) {
        super(message);
    }
}
