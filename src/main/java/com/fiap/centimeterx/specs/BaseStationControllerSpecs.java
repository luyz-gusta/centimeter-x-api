package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.basestation.BaseStationDetailResponseDTO;
import com.fiap.centimeterx.domain.dto.basestation.BaseStationResponseDTO;
import com.fiap.centimeterx.specs.error.ApiResponseInternalServerError;
import com.fiap.centimeterx.specs.error.ApiResponseNotFound;
import com.fiap.centimeterx.specs.error.ApiResponseUnauthorized;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@Tag(name = "Estações-base", description = "Catálogo de estações-base GNSS (rede IGS)")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
public interface BaseStationControllerSpecs {

    @Operation(summary = "Lista estações-base; com lat/lon, ordena por proximidade")
    List<BaseStationResponseDTO> list(
            @Parameter(description = "Latitude para ordenar por proximidade") @RequestParam(required = false) Double lat,
            @Parameter(description = "Longitude para ordenar por proximidade") @RequestParam(required = false) Double lon);

    @Operation(summary = "Detalhe da estação-base, incluindo a última atualização de produto GNSS")
    @ApiResponseNotFound
    BaseStationDetailResponseDTO getOne(@PathVariable UUID id);
}
