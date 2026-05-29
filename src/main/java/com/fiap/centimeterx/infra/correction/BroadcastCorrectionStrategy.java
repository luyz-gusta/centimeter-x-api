package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.FixStatus;
import org.springframework.stereotype.Component;

/**
 * Efemérides transmitidas (broadcast): sem correção precisa. A acurácia fica na
 * faixa métrica, então o melhor fix possível é SINGLE (nunca FIX/FLOAT). Sobrescreve
 * {@link #bestAchievableFix()}, demonstrando polimorfismo de comportamento.
 */
@Component
public class BroadcastCorrectionStrategy extends AbstractCorrectionStrategy {

    @Override
    public CorrectionSource source() {
        return CorrectionSource.BROADCAST;
    }

    @Override
    protected double baseHorizontalAccuracyCm() {
        return 80.0;
    }

    @Override
    protected FixStatus bestAchievableFix() {
        return FixStatus.SINGLE;
    }
}
