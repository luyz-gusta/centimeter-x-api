package com.fiap.centimeterx.infra.correction;

import com.fiap.centimeterx.domain.entities.FixStatus;
import com.fiap.centimeterx.infra.geo.GeoUtils;

/**
 * HERANÇA (POO): concentra o modelo de acurácia comum a todas as fontes. As
 * subclasses só declaram a acurácia-base da fonte e, opcionalmente, o melhor
 * fix possível. O cálculo é determinístico e explicável:
 *
 * <pre>
 *   acuráciaH = base * fatorDistância * fatorGeomagnético / fatorSatélites
 *   fatorDistância      = 1 + distânciaKm / 100        (baseline maior degrada)
 *   fatorGeomagnético   = 1 + Kp / 3                    (mais atividade degrada)
 *   fatorSatélites      = max(0.5, sqrt(satélites/12))  (mais satélites melhora)
 * </pre>
 *
 * O fix é classificado pela acurácia horizontal (≤5cm FIX, ≤50cm FLOAT, senão
 * SINGLE) e limitado pelo melhor fix que a fonte permite.
 */
public abstract class AbstractCorrectionStrategy implements CorrectionStrategy {

    /** Acurácia horizontal base (cm) da fonte em condições ideais. */
    protected abstract double baseHorizontalAccuracyCm();

    /** Melhor fix que a fonte permite (BROADCAST nunca alcança precisão fina). */
    protected FixStatus bestAchievableFix() {
        return FixStatus.FIX;
    }

    @Override
    public CorrectionResult compute(CorrectionContext ctx) {
        double distanceFactor = 1.0 + ctx.distanceKm() / 100.0;
        double geomagneticFactor = 1.0 + ctx.geomagneticKp() / 3.0;
        double satelliteFactor = Math.max(0.5, Math.sqrt(ctx.satellites() / 12.0));

        double horizontal = GeoUtils.round1(
                baseHorizontalAccuracyCm() * distanceFactor * geomagneticFactor / satelliteFactor);
        double vertical = GeoUtils.round1(horizontal * 1.7);

        FixStatus fix = capToBest(classify(horizontal), bestAchievableFix());
        String risk = classifyRisk(ctx.geomagneticKp());

        return new CorrectionResult(source(), fix, horizontal, vertical,
                ctx.satellites(), ctx.constellationLabel(), risk);
    }

    private FixStatus classify(double horizontalCm) {
        if (horizontalCm <= 5.0) {
            return FixStatus.FIX;
        }
        if (horizontalCm <= 50.0) {
            return FixStatus.FLOAT;
        }
        return FixStatus.SINGLE;
    }

    /**
     * Limita o fix ao melhor que a fonte permite. Na enum, FIX(0) é melhor que
     * FLOAT(1) e SINGLE(2); o resultado não pode ser melhor (ordinal menor) que
     * o teto da fonte.
     */
    private FixStatus capToBest(FixStatus computed, FixStatus best) {
        return computed.ordinal() < best.ordinal() ? best : computed;
    }

    /** Heurística de risco da sessão a partir da atividade geomagnética. */
    protected static String classifyRisk(double kp) {
        if (kp < 3.0) {
            return "LOW";
        }
        if (kp < 5.0) {
            return "MODERATE";
        }
        return "HIGH";
    }
}
