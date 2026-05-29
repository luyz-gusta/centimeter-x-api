package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * POLIMORFISMO (POO): resolve, em tempo de execução, a estratégia correta a
 * partir da fonte de correção disponível, sem nenhum {@code if}/{@code switch}
 * por tipo. O Spring injeta todas as {@link CorrectionStrategy} e o resolver as
 * indexa por {@link CorrectionSource}.
 */
@Component
public class CorrectionStrategyResolver {

    private final Map<CorrectionSource, CorrectionStrategy> strategiesBySource;

    public CorrectionStrategyResolver(List<CorrectionStrategy> strategies) {
        this.strategiesBySource = strategies.stream()
                .collect(Collectors.toMap(CorrectionStrategy::source, Function.identity()));
    }

    public CorrectionStrategy resolve(CorrectionSource source) {
        CorrectionStrategy strategy = strategiesBySource.get(source);
        if (strategy == null) {
            throw new IllegalStateException("Nenhuma estratégia de correção para a fonte " + source);
        }
        return strategy;
    }
}
