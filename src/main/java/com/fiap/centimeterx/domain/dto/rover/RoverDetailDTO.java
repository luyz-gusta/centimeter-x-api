package com.fiap.centimeterx.domain.dto.rover;

import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.RoverType;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Detalhe de rover (GET /rovers/{id}, POST e PUT). */
@Builder
public record RoverDetailDTO(
        UUID id,
        String name,
        RoverType type,
        RoverStatus status,
        BaseStationRefDTO baseStation,
        Double lastAccuracyCm,
        Double latitude,
        Double longitude,
        OffsetDateTime createdAt
) {
}
