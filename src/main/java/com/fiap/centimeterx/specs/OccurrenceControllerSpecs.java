package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.occurrence.CreateOccurrenceRequestDTO;
import com.fiap.centimeterx.domain.dto.occurrence.OccurrenceResponseDTO;
import com.fiap.centimeterx.domain.entities.OccurrenceType;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Tag(name = "Ocorrências", description = "Registro de ocorrências de campo (GPS + câmera)")
@ApiResponseInternalServerError
@ApiResponseUnauthorized
public interface OccurrenceControllerSpecs {

    @Operation(summary = "Registra uma ocorrência com foto (multipart)",
            description = "Multipart com a parte JSON 'data' (application/json) e a parte binária 'photo' "
                    + "(JPEG/PNG, máx 5 MB, validada por magic bytes).")
    @ApiResponseBadRequest
    @ApiResponseNotFound
    ResponseEntity<OccurrenceResponseDTO> create(
            @Valid @RequestPart("data") CreateOccurrenceRequestDTO data,
            @RequestPart("photo") MultipartFile photo);

    @Operation(summary = "Histórico de ocorrências do usuário (filtros por rover e tipo)")
    PageResponse<OccurrenceResponseDTO> list(
            @Parameter(description = "Filtra por rover") @RequestParam(required = false) UUID roverId,
            @Parameter(description = "Filtra por tipo") @RequestParam(required = false) OccurrenceType type,
            @ParameterObject Pageable pageable);

    @Operation(summary = "Serve a foto da ocorrência (Content-Disposition: attachment)")
    @ApiResponseNotFound
    ResponseEntity<byte[]> photo(@PathVariable UUID id);
}
