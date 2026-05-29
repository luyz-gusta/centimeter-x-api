package com.fiap.centimeterx.domain.dto.occurrence;

import com.fiap.centimeterx.domain.entities.Occurrence;
import com.fiap.centimeterx.domain.entities.OccurrenceType;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.UUID;

@Builder
public record OccurrenceResponseDTO(
        UUID id,
        UUID roverId,
        OccurrenceType type,
        String description,
        Double latitude,
        Double longitude,
        String photoUrl,
        OffsetDateTime createdAt
) {
    public static OccurrenceResponseDTO from(Occurrence o) {
        return OccurrenceResponseDTO.builder()
                .id(o.getId())
                .roverId(o.getRover().getId())
                .type(o.getType())
                .description(o.getDescription())
                .latitude(o.getLatitude())
                .longitude(o.getLongitude())
                .photoUrl(o.getPhotoUrl())
                .createdAt(o.getCreatedAt())
                .build();
    }
}
