package com.fiap.centimeterx.infra.audit;

import com.fiap.centimeterx.domain.entities.AuditLog;
import com.fiap.centimeterx.infra.security.CorrelationIdFilter;
import com.fiap.centimeterx.repositories.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * Registra eventos críticos na trilha de auditoria (login, criação/remoção de
 * recursos, ações de admin, cálculo de sessão). Best-effort: uma falha de
 * auditoria nunca quebra o fluxo principal. Não grava senha, token nem PII.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, UUID actorId, String resourceType, String resourceId, String detail) {
        try {
            AuditLog entry = AuditLog.builder()
                    .action(action)
                    .actorId(actorId)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .detail(truncate(detail))
                    .correlationId(MDC.get(CorrelationIdFilter.MDC_KEY))
                    .ip(currentIp())
                    .build();
            auditLogRepository.save(entry);
            log.info("Auditoria: action={} resource={}:{} actor={}", action, resourceType, resourceId, actorId);
        } catch (Exception e) {
            log.warn("Falha ao registrar auditoria para action={}: {}", action, e.getMessage());
        }
    }

    private String currentIp() {
        try {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest req = attrs.getRequest();
                String xff = req.getHeader("X-Forwarded-For");
                if (xff != null && !xff.isBlank()) {
                    return xff.split(",")[0].trim();
                }
                return req.getRemoteAddr();
            }
        } catch (Exception ignored) {
            // contexto sem request (ex.: job @Scheduled): sem IP
        }
        return null;
    }

    private String truncate(String detail) {
        if (detail == null) {
            return null;
        }
        return detail.length() > 500 ? detail.substring(0, 500) : detail;
    }
}
