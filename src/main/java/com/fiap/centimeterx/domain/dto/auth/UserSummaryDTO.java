package com.fiap.centimeterx.domain.dto.auth;

import com.fiap.centimeterx.domain.entities.User;
import lombok.Builder;

import java.util.UUID;

/**
 * Visão pública do usuário (id, nome, e-mail). Nunca expõe o hash da senha nem
 * o papel em respostas de cadastro/login, conforme o contrato.
 */
@Builder
public record UserSummaryDTO(
        UUID id,
        String name,
        String email
) {
    public static UserSummaryDTO from(User user) {
        return UserSummaryDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .build();
    }
}
