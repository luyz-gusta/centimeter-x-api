package com.fiap.centimeterx.domain.dto.session;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

/**
 * Posição aproximada do rover (opcional), vinda do GPS comum do dispositivo.
 * Ambos os campos são opcionais; se ausentes, assume-se o rover junto à base.
 */
public record StartSessionRequestDTO(
        @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude
) {
}
