package com.fiap.centimeterx.domain.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Estação-base GNSS de referência (estação IGS real). Administrada por usuários
 * ADMIN. As constelações suportadas são armazenadas como CSV via
 * {@link StringListConverter} para manter o DDL portável.
 */
@Entity
@Table(name = "base_stations", indexes = {
        @Index(name = "idx_base_station_code", columnList = "code", unique = true),
        @Index(name = "idx_base_station_coords", columnList = "latitude, longitude")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaseStation {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @Builder.Default
    private UUID id = UUID.randomUUID();

    /** Código IGS de 4 caracteres (ex.: BRAZ, CHPI, POVE). */
    @Column(name = "code", nullable = false, unique = true, length = 16)
    private String code;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "latitude", nullable = false)
    private Double latitude;

    @Column(name = "longitude", nullable = false)
    private Double longitude;

    @Column(name = "online", nullable = false)
    @Builder.Default
    private boolean online = true;

    @Convert(converter = StringListConverter.class)
    @Column(name = "constellations", nullable = false, length = 200)
    @Builder.Default
    private List<String> constellations = new ArrayList<>();

    /** Quando o ingestor atualizou os produtos GNSS desta estação pela última vez. */
    @Column(name = "last_product_update")
    private OffsetDateTime lastProductUpdate;
}
