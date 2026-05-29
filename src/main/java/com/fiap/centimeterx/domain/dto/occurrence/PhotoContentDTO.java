package com.fiap.centimeterx.domain.dto.occurrence;

/** Conteúdo binário de uma foto de ocorrência, para servir com o content-type correto. */
public record PhotoContentDTO(byte[] content, String contentType, String filename) {
}
