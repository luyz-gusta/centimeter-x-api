package com.fiap.centimeterx.domain.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Resultado de uma sessão de correção GNSS computada para um rover. Persiste a
 * acurácia resultante e os fatores que a explicam (fonte do produto, satélites,
 * distância à base e atividade geomagnética da NASA), tornando o cálculo
 * auditável e explicável. Os campos extras de explicabilidade não aparecem na
 * resposta do contrato; servem para auditoria e para a heurística de risco.
 */
@Entity
@Table(name = "correction_sessions", indexes = {
        @Index(name = "idx_session_rover", columnList = "rover_id"),
        @Index(name = "idx_session_started_at", columnList = "started_at")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CorrectionSession {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @Builder.Default
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rover_id", nullable = false)
    private Rover rover;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "base_station_id", nullable = false)
    private BaseStation baseStation;

    @Column(name = "constellation", nullable = false, length = 60)
    private String constellation;

    @Enumerated(EnumType.STRING)
    @Column(name = "fix_status", nullable = false, length = 10)
    private FixStatus fixStatus;

    @Column(name = "horizontal_accuracy_cm", nullable = false)
    private Double horizontalAccuracyCm;

    @Column(name = "vertical_accuracy_cm", nullable = false)
    private Double verticalAccuracyCm;

    @Column(name = "satellites_used", nullable = false)
    private Integer satellitesUsed;

    @Enumerated(EnumType.STRING)
    @Column(name = "correction_source", nullable = false, length = 20)
    private CorrectionSource correctionSource;

    // ----- Explicabilidade do cálculo (não exposto no contrato REST/SOAP) -----

    @Column(name = "rover_latitude")
    private Double roverLatitude;

    @Column(name = "rover_longitude")
    private Double roverLongitude;

    @Column(name = "distance_km")
    private Double distanceKm;

    /** Índice Kp de atividade geomagnética usado no cálculo (0 a 9). */
    @Column(name = "geomagnetic_kp")
    private Double geomagneticKp;

    /** Origem do dado de clima espacial: NASA_DONKI ou NOMINAL_FALLBACK. */
    @Column(name = "space_weather_source", length = 30)
    private String spaceWeatherSource;

    /** Classificação heurística de risco da sessão: LOW, MODERATE, HIGH. */
    @Column(name = "risk_level", length = 10)
    private String riskLevel;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @PrePersist
    void onCreate() {
        if (startedAt == null) {
            startedAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }
}
