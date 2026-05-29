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
 * Produto GNSS ingerido para uma estação-base (simula a chegada de produtos
 * SP3/CLK do IGS/CDDIS). É populado por um worker {@code @Scheduled} fora do
 * caminho de request. A sessão de correção lê o produto mais recente da estação;
 * se não houver produto, a rota de sessão responde 409.
 */
@Entity
@Table(name = "gnss_products", indexes = {
        @Index(name = "idx_gnss_product_station", columnList = "base_station_id"),
        @Index(name = "idx_gnss_product_epoch", columnList = "epoch")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GnssProduct {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @Builder.Default
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "base_station_id", nullable = false)
    private BaseStation baseStation;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private CorrectionSource source;

    /** Época de referência do produto (instante para o qual ele é válido). */
    @Column(name = "epoch", nullable = false)
    private OffsetDateTime epoch;

    /** Referência simbólica do produto (ex.: nome do arquivo SP3/CLK simulado). */
    @Column(name = "storage_ref", nullable = false, length = 200)
    private String storageRef;

    @Column(name = "ingested_at", nullable = false)
    private OffsetDateTime ingestedAt;

    @PrePersist
    void onCreate() {
        if (ingestedAt == null) {
            ingestedAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }
}
