package com.fiap.centimeterx.infra.correction;

/**
 * Entrada imutável do cálculo de correção GNSS (Encapsulamento: dados agrupados
 * e somente leitura). Reúne os fatores que afetam a acurácia resultante.
 *
 * @param baseStationCode   código da estação-base de referência
 * @param distanceKm        distância do rover à estação (baseline); maior baseline degrada a acurácia
 * @param satellites        número de satélites efetivamente usados
 * @param geomagneticKp     índice Kp de atividade geomagnética (0 a 9) vindo da NASA
 * @param constellationLabel rótulo das constelações combinadas (ex.: GPS+GALILEO)
 */
public record CorrectionContext(
        String baseStationCode,
        double distanceKm,
        int satellites,
        double geomagneticKp,
        String constellationLabel
) {
}
