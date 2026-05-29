package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.session.CorrectionSessionResponseDTO;
import com.fiap.centimeterx.domain.dto.session.StartSessionRequestDTO;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.specs.error.ApiResponseBadRequest;
import com.fiap.centimeterx.specs.error.ApiResponseConflict;
import com.fiap.centimeterx.specs.error.ApiResponseInternalServerError;
import com.fiap.centimeterx.specs.error.ApiResponseNotFound;
import com.fiap.centimeterx.specs.error.ApiResponseUnauthorized;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.OffsetDateTime;
import java.util.UUID;

@Tag(name = "Sessões de correção", description = "Cálculo e histórico de sessões de correção GNSS")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
public interface SessionControllerSpecs {

    @Operation(summary = "Inicia uma sessão de correção para o rover",
            description = "Computa a correção (REST e SOAP compartilham a mesma regra). Retorna 409 se a "
                    + "estação ainda não tiver produto GNSS ingerido.")
    @ApiResponseBadRequest
    @ApiResponseNotFound
    @ApiResponseConflict
    ResponseEntity<CorrectionSessionResponseDTO> start(
            @PathVariable UUID roverId,
            @Valid @RequestBody(required = false) StartSessionRequestDTO request);

    @Operation(summary = "Histórico de sessões do usuário (filtros por rover e período)")
    PageResponse<CorrectionSessionResponseDTO> history(
            @Parameter(description = "Filtra por rover") @RequestParam(required = false) UUID roverId,
            @Parameter(description = "Início do período (ISO-8601)") @RequestParam(required = false) OffsetDateTime from,
            @Parameter(description = "Fim do período (ISO-8601)") @RequestParam(required = false) OffsetDateTime to,
            @ParameterObject Pageable pageable);

    @Operation(summary = "Detalhe/status de uma sessão (pode ser consultado em polling)")
    @ApiResponseNotFound
    CorrectionSessionResponseDTO getOne(@PathVariable UUID id);
}
