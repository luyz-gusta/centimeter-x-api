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
 * Ocorrência de campo registrada pelo operador (recurso mobile GPS + câmera).
 * A foto é salva em object storage e apenas a URL é guardada aqui.
 */
@Entity
@Table(name = "occurrences", indexes = {
        @Index(name = "idx_occurrence_rover", columnList = "rover_id"),
        @Index(name = "idx_occurrence_created_at", columnList = "created_at")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Occurrence {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @Builder.Default
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rover_id", nullable = false)
    private Rover rover;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private OccurrenceType type;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "latitude", nullable = false)
    private Double latitude;

    @Column(name = "longitude", nullable = false)
    private Double longitude;

    /** Referência interna do arquivo no storage (não exposta ao cliente). */
    @Column(name = "storage_ref", length = 300)
    private String storageRef;

    /** URL pública relativa para servir a foto (ex.: /occurrences/{id}/photo). */
    @Column(name = "photo_url", length = 300)
    private String photoUrl;

    @Column(name = "photo_content_type", length = 50)
    private String photoContentType;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }
}
