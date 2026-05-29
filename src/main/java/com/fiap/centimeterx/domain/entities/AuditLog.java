package com.fiap.centimeterx.domain.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
 * Trilha de auditoria de eventos críticos (login sucesso/falha, criação e
 * remoção de recursos, ações de admin, cálculo de sessão). Não registra senha,
 * token nem PII sensível, apenas identificadores e metadados.
 */
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_created_at", columnList = "created_at"),
        @Index(name = "idx_audit_actor", columnList = "actor_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    @Builder.Default
    private UUID id = UUID.randomUUID();

    /** Ação/evento (ex.: LOGIN_SUCCESS, ROVER_CREATED, SESSION_COMPUTED). */
    @Column(name = "action", nullable = false, length = 60)
    private String action;

    /** Usuário que executou a ação (pode ser nulo em falha de login). */
    @Column(name = "actor_id")
    private UUID actorId;

    /** Tipo do recurso afetado (ex.: ROVER, SESSION, OCCURRENCE). */
    @Column(name = "resource_type", length = 40)
    private String resourceType;

    @Column(name = "resource_id", length = 80)
    private String resourceId;

    /** Detalhe não sensível, já sanitizado. */
    @Column(name = "detail", length = 500)
    private String detail;

    @Column(name = "correlation_id", length = 40)
    private String correlationId;

    @Column(name = "ip", length = 60)
    private String ip;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }
}
