package com.fiap.centimeterx.infra.external;

/**
 * Condição de clima espacial usada no cálculo da correção.
 *
 * @param kp      índice geomagnético planetário (0 a 9); maior = mais perturbação ionosférica
 * @param source  origem do dado: NASA_DONKI ou NOMINAL_FALLBACK
 * @param summary descrição curta e legível
 */
public record SpaceWeather(double kp, String source, String summary) {

    public static final String SOURCE_NASA = "NASA_DONKI";
    public static final String SOURCE_FALLBACK = "NOMINAL_FALLBACK";

    public static SpaceWeather fallback(double kp, String reason) {
        return new SpaceWeather(kp, SOURCE_FALLBACK, reason);
    }
}
