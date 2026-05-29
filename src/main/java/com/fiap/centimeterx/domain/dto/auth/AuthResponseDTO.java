package com.fiap.centimeterx.domain.dto.auth;

import lombok.Builder;

/**
 * Resposta de login e refresh, no formato exato do contrato:
 * {@code accessToken, refreshToken, tokenType, expiresIn, user}.
 */
@Builder
public record AuthResponseDTO(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserSummaryDTO user
) {
}
