package com.fiap.centimeterx.domain.dto.dashboard;

import lombok.Builder;

import java.time.OffsetDateTime;

/** Resumo da tela inicial, no formato exato do contrato (rota 16). */
@Builder
public record DashboardResponseDTO(
        long activeRovers,
        long totalRovers,
        long onlineBaseStations,
        Double lastAccuracyCm,
        OffsetDateTime lastSessionAt,
        long recentOccurrences
) {
}
