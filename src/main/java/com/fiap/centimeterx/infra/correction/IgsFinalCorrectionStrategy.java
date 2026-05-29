package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import org.springframework.stereotype.Component;

/** Produto IGS Final: o mais preciso. Permite fix centimétrico. */
@Component
public class IgsFinalCorrectionStrategy extends AbstractCorrectionStrategy {

    @Override
    public CorrectionSource source() {
        return CorrectionSource.IGS_FINAL;
    }

    @Override
    protected double baseHorizontalAccuracyCm() {
        return 1.0;
    }
}
