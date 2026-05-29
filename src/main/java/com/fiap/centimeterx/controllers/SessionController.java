package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.session.CorrectionSessionResponseDTO;
import com.fiap.centimeterx.domain.dto.session.StartSessionRequestDTO;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.infra.security.SecurityUtils;
import com.fiap.centimeterx.service.CorrectionService;
import com.fiap.centimeterx.specs.SessionControllerSpecs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SessionController implements SessionControllerSpecs {

    private final CorrectionService correctionService;

    @Override
    @PostMapping("/rovers/{roverId}/sessions")
    public ResponseEntity<CorrectionSessionResponseDTO> start(
            @PathVariable UUID roverId,
            @Valid @RequestBody(required = false) StartSessionRequestDTO request) {
        CorrectionSessionResponseDTO created =
                correctionService.startForOwner(roverId, request, SecurityUtils.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Override
    @GetMapping("/sessions")
    public PageResponse<CorrectionSessionResponseDTO> history(
            @RequestParam(required = false) UUID roverId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return correctionService.history(SecurityUtils.requireCurrentUser(), roverId, from, to, pageable);
    }

    @Override
    @GetMapping("/sessions/{id}")
    public CorrectionSessionResponseDTO getOne(@PathVariable UUID id) {
        return correctionService.getForOwner(id, SecurityUtils.requireCurrentUser());
    }
}
