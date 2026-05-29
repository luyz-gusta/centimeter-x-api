package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.basestation.BaseStationDetailResponseDTO;
import com.fiap.centimeterx.domain.dto.basestation.CreateBaseStationRequestDTO;
import com.fiap.centimeterx.specs.error.ApiResponseBadRequest;
import com.fiap.centimeterx.specs.error.ApiResponseConflict;
import com.fiap.centimeterx.specs.error.ApiResponseForbidden;
import com.fiap.centimeterx.specs.error.ApiResponseInternalServerError;
import com.fiap.centimeterx.specs.error.ApiResponseUnauthorized;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@Tag(name = "Administração", description = "Operações restritas ao papel ADMIN (estações-base e ingestor)")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
@ApiResponseForbidden
public interface AdminControllerSpecs {

    @Operation(summary = "Cadastra uma estação-base (ADMIN)")
    @ApiResponseBadRequest
    @ApiResponseConflict
    ResponseEntity<BaseStationDetailResponseDTO> createBaseStation(@Valid @RequestBody CreateBaseStationRequestDTO request);

    @Operation(summary = "Dispara a ingestão de produtos GNSS sob demanda (ADMIN)")
    ResponseEntity<Map<String, Object>> triggerIngestion();
}
