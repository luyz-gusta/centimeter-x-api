package com.fiap.centimeterx;

import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.FixStatus;
import com.fiap.centimeterx.infra.correction.BroadcastCorrectionStrategy;
import com.fiap.centimeterx.infra.correction.CorrectionContext;
import com.fiap.centimeterx.infra.correction.CorrectionResult;
import com.fiap.centimeterx.infra.correction.CorrectionStrategyResolver;
import com.fiap.centimeterx.infra.correction.IgsFinalCorrectionStrategy;
import com.fiap.centimeterx.infra.correction.IgsRapidCorrectionStrategy;
import com.fiap.centimeterx.infra.correction.IgsUltraCorrectionStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes unitários (sem Spring) das estratégias polimórficas de correção (POO).
 * Verificam a ordenação de qualidade entre as fontes, o teto de fix do BROADCAST
 * e a classificação de risco a partir da atividade geomagnética.
 */
class CorrectionStrategyTest {

    private final IgsFinalCorrectionStrategy igsFinal = new IgsFinalCorrectionStrategy();
    private final IgsRapidCorrectionStrategy igsRapid = new IgsRapidCorrectionStrategy();
    private final IgsUltraCorrectionStrategy igsUltra = new IgsUltraCorrectionStrategy();
    private final BroadcastCorrectionStrategy broadcast = new BroadcastCorrectionStrategy();

    private CorrectionContext context(double kp) {
        return new CorrectionContext("BRAZ", 0.0, 12, kp, "GPS+GALILEO");
    }

    @Test
    void ordemDeQualidadeEntreFontes() {
        CorrectionContext ctx = context(0.0);
        double finalAcc = igsFinal.compute(ctx).horizontalAccuracyCm();
        double rapidAcc = igsRapid.compute(ctx).horizontalAccuracyCm();
        double ultraAcc = igsUltra.compute(ctx).horizontalAccuracyCm();
        double broadcastAcc = broadcast.compute(ctx).horizontalAccuracyCm();

        assertThat(finalAcc).isLessThan(rapidAcc);
        assertThat(rapidAcc).isLessThan(ultraAcc);
        assertThat(ultraAcc).isLessThan(broadcastAcc);
    }

    @Test
    void igsFinalAlcancaFixCentimetrico() {
        CorrectionResult result = igsFinal.compute(context(0.0));
        assertThat(result.fixStatus()).isEqualTo(FixStatus.FIX);
        assertThat(result.source()).isEqualTo(CorrectionSource.IGS_FINAL);
        assertThat(result.horizontalAccuracyCm()).isLessThanOrEqualTo(5.0);
    }

    @Test
    void broadcastNuncaPassaDeSingle() {
        assertThat(broadcast.compute(context(0.0)).fixStatus()).isEqualTo(FixStatus.SINGLE);
        assertThat(broadcast.compute(context(8.0)).fixStatus()).isEqualTo(FixStatus.SINGLE);
    }

    @Test
    void atividadeGeomagneticaDegradaAcuraciaEDefineRisco() {
        CorrectionResult calmo = igsRapid.compute(context(1.0));
        CorrectionResult tempestade = igsRapid.compute(context(8.0));

        assertThat(tempestade.horizontalAccuracyCm()).isGreaterThan(calmo.horizontalAccuracyCm());
        assertThat(calmo.riskLevel()).isEqualTo("LOW");
        assertThat(igsRapid.compute(context(4.0)).riskLevel()).isEqualTo("MODERATE");
        assertThat(tempestade.riskLevel()).isEqualTo("HIGH");
    }

    @Test
    void resolverEscolheEstrategiaPelaFonteSemIfPorTipo() {
        CorrectionStrategyResolver resolver = new CorrectionStrategyResolver(
                List.of(igsFinal, igsRapid, igsUltra, broadcast));

        assertThat(resolver.resolve(CorrectionSource.IGS_FINAL)).isSameAs(igsFinal);
        assertThat(resolver.resolve(CorrectionSource.BROADCAST)).isSameAs(broadcast);
    }
}
