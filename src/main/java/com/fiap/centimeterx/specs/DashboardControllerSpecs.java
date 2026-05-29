package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.dashboard.DashboardResponseDTO;
import com.fiap.centimeterx.specs.error.ApiResponseInternalServerError;
import com.fiap.centimeterx.specs.error.ApiResponseUnauthorized;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Dashboard", description = "Resumo para a tela inicial")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
public interface DashboardControllerSpecs {

    @Operation(summary = "Resumo do usuário (rovers, estações online, última acurácia, ocorrências recentes)")
    DashboardResponseDTO dashboard();
}
