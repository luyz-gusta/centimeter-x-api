package com.fiap.centimeterx.domain.dto.rover;

import lombok.Builder;

import java.util.UUID;

/**
 * Referência resumida da estação-base aninhada no detalhe do rover, com a
 * distância (km) da última posição conhecida do rover até a estação.
 */
@Builder
public record BaseStationRefDTO(
        UUID id,
        String code,
        String name,
        Double latitude,
        Double longitude,
        Double distanceKm
) {
}
