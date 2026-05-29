package com.fiap.centimeterx.domain.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cadastro de usuário. A senha exige no mínimo 8 caracteres (requisito de
 * segurança), além da verificação de senhas comuns na camada de serviço.
 */
public record RegisterRequestDTO(
        @NotBlank @Size(min = 2, max = 120) String name,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(min = 8, max = 72) String password
) {
}
