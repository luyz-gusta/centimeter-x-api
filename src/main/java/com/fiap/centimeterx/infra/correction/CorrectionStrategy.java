package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;

/**
 * ABSTRAÇÃO (POO): contrato de uma estratégia de correção GNSS. Cada fonte de
 * produto (IGS_FINAL, IGS_RAPID, IGS_ULTRA, BROADCAST) tem sua própria
 * implementação, escolhida em tempo de execução pelo {@link CorrectionStrategyResolver}.
 */
public interface CorrectionStrategy {

    /** Fonte de correção que esta estratégia atende. */
    CorrectionSource source();

    /** Calcula a correção (acurácia, fix, risco) a partir do contexto. */
    CorrectionResult compute(CorrectionContext context);
}
