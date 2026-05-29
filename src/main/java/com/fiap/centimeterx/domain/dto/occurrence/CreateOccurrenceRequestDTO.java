package com.fiap.centimeterx.domain.dto.occurrence;

import com.fiap.centimeterx.domain.entities.OccurrenceType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Parte JSON (campo {@code data}) do multipart de criação de ocorrência. A foto
 * vai em parte binária separada (não base64 em JSON, por segurança e tamanho).
 */
public record CreateOccurrenceRequestDTO(
        @NotNull UUID roverId,
        @NotNull OccurrenceType type,
        @Size(max = 500) String description,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude
) {
}
