package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.auth.UserSummaryDTO;
import com.fiap.centimeterx.specs.error.ApiResponseInternalServerError;
import com.fiap.centimeterx.specs.error.ApiResponseUnauthorized;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Perfil", description = "Dados do usuário autenticado")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
public interface MeControllerSpecs {

    @Operation(summary = "Dados do usuário logado")
    ResponseEntity<UserSummaryDTO> me();
}
