package com.fiap.centimeterx.domain.dto.session;

import com.fiap.centimeterx.domain.entities.CorrectionSession;
import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.FixStatus;
import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Resposta de sessão de correção, no formato exato do contrato (rotas 11/12/13).
 * Os campos de explicabilidade (Kp, risco, distância) ficam apenas persistidos.
 */
@Builder
public record CorrectionSessionResponseDTO(
        UUID id,
        UUID roverId,
        UUID baseStationId,
        String baseStationCode,
        String constellation,
        FixStatus fixStatus,
        Double horizontalAccuracyCm,
        Double verticalAccuracyCm,
        Integer satellitesUsed,
        CorrectionSource correctionSource,
        OffsetDateTime startedAt
) {
    public static CorrectionSessionResponseDTO from(CorrectionSession s) {
        return CorrectionSessionResponseDTO.builder()
                .id(s.getId())
                .roverId(s.getRover().getId())
                .baseStationId(s.getBaseStation().getId())
                .baseStationCode(s.getBaseStation().getCode())
                .constellation(s.getConstellation())
                .fixStatus(s.getFixStatus())
                .horizontalAccuracyCm(s.getHorizontalAccuracyCm())
                .verticalAccuracyCm(s.getVerticalAccuracyCm())
                .satellitesUsed(s.getSatellitesUsed())
                .correctionSource(s.getCorrectionSource())
                .startedAt(s.getStartedAt())
                .build();
    }
}
