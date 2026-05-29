package com.fiap.centimeterx.domain.dto.rover;

import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.RoverType;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Item de listagem de rover (GET /rovers). */
@Builder
public record RoverListItemDTO(
        UUID id,
        String name,
        RoverType type,
        RoverStatus status,
        UUID baseStationId,
        Double lastAccuracyCm,
        OffsetDateTime lastSessionAt
) {
}
