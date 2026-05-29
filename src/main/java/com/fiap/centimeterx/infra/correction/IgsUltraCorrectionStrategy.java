package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import org.springframework.stereotype.Component;

/** Produto IGS Ultra-Rapid: disponível quase em tempo real, precisão um pouco menor. */
@Component
public class IgsUltraCorrectionStrategy extends AbstractCorrectionStrategy {

    @Override
    public CorrectionSource source() {
        return CorrectionSource.IGS_ULTRA;
    }

    @Override
    protected double baseHorizontalAccuracyCm() {
        return 2.5;
    }
}
