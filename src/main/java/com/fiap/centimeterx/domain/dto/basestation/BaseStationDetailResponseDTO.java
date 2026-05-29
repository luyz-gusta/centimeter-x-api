package com.fiap.centimeterx.domain.dto.basestation;

import com.fiap.centimeterx.domain.entities.BaseStation;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Detalhe da estação-base (GET /base-stations/{id}), com a última atualização de produto GNSS. */
@Builder
public record BaseStationDetailResponseDTO(
        UUID id,
        String code,
        String name,
        Double latitude,
        Double longitude,
        boolean online,
        List<String> constellations,
        OffsetDateTime lastProductUpdate
) {
    public static BaseStationDetailResponseDTO from(BaseStation s) {
        return BaseStationDetailResponseDTO.builder()
                .id(s.getId())
                .code(s.getCode())
                .name(s.getName())
                .latitude(s.getLatitude())
                .longitude(s.getLongitude())
                .online(s.isOnline())
                .constellations(s.getConstellations())
                .lastProductUpdate(s.getLastProductUpdate())
                .build();
    }
}
