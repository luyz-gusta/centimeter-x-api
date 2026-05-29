package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.rover.CreateRoverRequestDTO;
import com.fiap.centimeterx.domain.dto.rover.RoverDetailDTO;
import com.fiap.centimeterx.domain.dto.rover.RoverListItemDTO;
import com.fiap.centimeterx.domain.dto.rover.UpdateRoverRequestDTO;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.specs.error.ApiResponseBadRequest;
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

import java.util.UUID;

@Tag(name = "Rovers", description = "CRUD dos equipamentos de campo do usuário (anti-IDOR por dono)")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
public interface RoverControllerSpecs {

    @Operation(summary = "Lista os rovers do usuário (busca por nome e paginação)")
    PageResponse<RoverListItemDTO> list(
            @Parameter(description = "Filtro por nome do rover") @RequestParam(required = false) String search,
            @ParameterObject Pageable pageable);

    @Operation(summary = "Detalhe de um rover")
    @ApiResponseNotFound
    RoverDetailDTO getOne(@PathVariable UUID id);

    @Operation(summary = "Cadastra um rover")
    @ApiResponseBadRequest
    @ApiResponseNotFound
    ResponseEntity<RoverDetailDTO> create(@Valid @RequestBody CreateRoverRequestDTO request);

    @Operation(summary = "Atualiza um rover")
    @ApiResponseBadRequest
    @ApiResponseNotFound
    RoverDetailDTO update(@PathVariable UUID id, @Valid @RequestBody UpdateRoverRequestDTO request);

    @Operation(summary = "Remove um rover")
    @ApiResponseNotFound
    ResponseEntity<Void> delete(@PathVariable UUID id);
}
