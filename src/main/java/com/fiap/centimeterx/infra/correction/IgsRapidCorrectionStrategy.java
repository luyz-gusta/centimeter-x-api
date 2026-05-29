package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import org.springframework.stereotype.Component;

/** Produto IGS Rapid: ligeiramente menos preciso que o Final, ainda centimétrico. */
@Component
public class IgsRapidCorrectionStrategy extends AbstractCorrectionStrategy {

    @Override
    public CorrectionSource source() {
        return CorrectionSource.IGS_RAPID;
    }

    @Override
    protected double baseHorizontalAccuracyCm() {
        return 1.5;
    }
}
