package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.FixStatus;

/**
 * Saída imutável do cálculo de correção GNSS, produzida polimorficamente por
 * uma {@link CorrectionStrategy}. O {@code riskLevel} é uma classificação
 * heurística (toque de IA explicável) a partir da atividade geomagnética.
 */
public record CorrectionResult(
        CorrectionSource source,
        FixStatus fixStatus,
        double horizontalAccuracyCm,
        double verticalAccuracyCm,
        int satellitesUsed,
        String constellation,
        String riskLevel
) {
}
