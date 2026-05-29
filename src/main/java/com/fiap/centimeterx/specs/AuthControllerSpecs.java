package com.fiap.centimeterx.specs;

import com.fiap.centimeterx.domain.dto.auth.AuthResponseDTO;
import com.fiap.centimeterx.domain.dto.auth.LoginRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.LogoutRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.RefreshRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.RegisterRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.UserSummaryDTO;
import com.fiap.centimeterx.specs.error.ApiResponseBadRequest;
import com.fiap.centimeterx.specs.error.ApiResponseConflict;
import com.fiap.centimeterx.specs.error.ApiResponseInternalServerError;
import com.fiap.centimeterx.specs.error.ApiResponseTooManyRequests;
import com.fiap.centimeterx.specs.error.ApiResponseUnauthorized;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Contrato Swagger das rotas de autenticação. São públicas (sem Bearer), por isso
 * {@link SecurityRequirements} vazio remove o cadeado do Swagger nessas operações.
 */
@Tag(name = "Autenticação", description = "Cadastro, login, refresh rotativo e logout (JWT)")
@ApiResponseInternalServerError
@ApiResponseTooManyRequests
@SecurityRequirements
public interface AuthControllerSpecs {

    @Operation(summary = "Cadastra um novo usuário")
    @ApiResponseBadRequest
    @ApiResponseConflict
    ResponseEntity<UserSummaryDTO> register(@Valid @RequestBody RegisterRequestDTO request);

    @Operation(summary = "Autentica e retorna access token + refresh token")
    @ApiResponseBadRequest
    @ApiResponseUnauthorized
    ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request);

    @Operation(summary = "Renova o access token a partir de um refresh token válido (rotaciona o refresh)")
    @ApiResponseBadRequest
    @ApiResponseUnauthorized
    ResponseEntity<AuthResponseDTO> refresh(@Valid @RequestBody RefreshRequestDTO request);

    @Operation(summary = "Revoga o refresh token informado (logout)")
    @ApiResponseBadRequest
    ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequestDTO request);
}
