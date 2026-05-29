package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.basestation.BaseStationDetailResponseDTO;
import com.fiap.centimeterx.domain.dto.basestation.CreateBaseStationRequestDTO;
import com.fiap.centimeterx.infra.errors.exceptions.BusinessRuleException;
import com.fiap.centimeterx.infra.ingestor.GnssIngestor;
import com.fiap.centimeterx.infra.security.SecurityUtils;
import com.fiap.centimeterx.service.BaseStationService;
import com.fiap.centimeterx.specs.AdminControllerSpecs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Rotas administrativas (papel ADMIN). Demonstram o RBAC via {@code @PreAuthorize}:
 * um usuário comum recebe 403. O ingestor é injetado via {@link ObjectProvider}
 * para não acoplar a este controller quando estiver desabilitado.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController implements AdminControllerSpecs {

    private final BaseStationService baseStationService;
    private final ObjectProvider<GnssIngestor> gnssIngestorProvider;

    @Override
    @PostMapping("/base-stations")
    public ResponseEntity<BaseStationDetailResponseDTO> createBaseStation(
            @Valid @RequestBody CreateBaseStationRequestDTO request) {
        BaseStationDetailResponseDTO created =
                baseStationService.create(request, SecurityUtils.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Override
    @PostMapping("/gnss/ingest")
    public ResponseEntity<Map<String, Object>> triggerIngestion() {
        GnssIngestor ingestor = gnssIngestorProvider.getIfAvailable();
        if (ingestor == null) {
            throw new BusinessRuleException("O ingestor GNSS está desabilitado (app.ingestor.enabled=false).");
        }
        ingestor.ingest();
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Ingestão de produtos GNSS executada."));
    }
}
