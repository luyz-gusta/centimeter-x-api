package com.fiap.centimeterx.domain.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequestDTO(
        @NotBlank String refreshToken
) {
}
