package com.fiap.centimeterx.domain.dto.basestation;

import com.fiap.centimeterx.domain.entities.BaseStation;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

/** Item de listagem de estação-base (GET /base-stations). */
@Builder
public record BaseStationResponseDTO(
        UUID id,
        String code,
        String name,
        Double latitude,
        Double longitude,
        boolean online,
        List<String> constellations
) {
    public static BaseStationResponseDTO from(BaseStation s) {
        return BaseStationResponseDTO.builder()
                .id(s.getId())
                .code(s.getCode())
                .name(s.getName())
                .latitude(s.getLatitude())
                .longitude(s.getLongitude())
                .online(s.isOnline())
                .constellations(s.getConstellations())
                .build();
    }
}
