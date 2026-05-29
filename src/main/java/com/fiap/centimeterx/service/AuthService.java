package com.fiap.centimeterx.service;

import com.fiap.centimeterx.domain.dto.auth.AuthResponseDTO;
import com.fiap.centimeterx.domain.dto.auth.LoginRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.RegisterRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.UserSummaryDTO;
import com.fiap.centimeterx.domain.entities.RefreshToken;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.domain.entities.UserRole;
import com.fiap.centimeterx.infra.audit.AuditService;
import com.fiap.centimeterx.infra.errors.exceptions.DuplicateResourceException;
import com.fiap.centimeterx.infra.errors.exceptions.InvalidCredentialsException;
import com.fiap.centimeterx.infra.security.JwtService;
import com.fiap.centimeterx.infra.security.PasswordPolicy;
import com.fiap.centimeterx.repositories.RefreshTokenRepository;
import com.fiap.centimeterx.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

/**
 * Regras de autenticação: cadastro, login, refresh rotativo e logout.
 *
 * Segurança: senhas com BCrypt (cost 12), refresh token persistido só como hash
 * e rotacionado a cada uso, mensagens de falha genéricas e auditoria de eventos.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PasswordPolicy passwordPolicy;
    private final AuditService auditService;

    @Transactional
    public UserSummaryDTO register(RegisterRequestDTO request) {
        String email = normalizeEmail(request.email());
        passwordPolicy.validate(request.password());
        if (userRepository.existsByEmail(email)) {
            throw DuplicateResourceException.of("Usuário", "e-mail", email);
        }
        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.USER)
                .active(true)
                .build();
        user = userRepository.save(user);
        auditService.record("USER_REGISTERED", user.getId(), "USER", user.getId().toString(), "Novo cadastro");
        return UserSummaryDTO.from(user);
    }

    @Transactional
    public AuthResponseDTO login(LoginRequestDTO request) {
        String email = normalizeEmail(request.email());
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditService.record("LOGIN_FAILURE", user == null ? null : user.getId(), "USER", email, "Credenciais inválidas");
            throw new InvalidCredentialsException();
        }
        AuthResponseDTO response = issueTokens(user);
        auditService.record("LOGIN_SUCCESS", user.getId(), "USER", user.getId().toString(), "Login efetuado");
        return response;
    }

    @Transactional
    public AuthResponseDTO refresh(String refreshTokenValue) {
        String hash = jwtService.hashRefreshToken(refreshTokenValue);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash).orElse(null);
        if (stored == null || !stored.isActive()) {
            throw new InvalidCredentialsException("Refresh token inválido ou expirado.");
        }
        // Rotação: o token anterior é invalidado e um novo par é emitido.
        stored.revoke();
        refreshTokenRepository.save(stored);
        User user = stored.getUser();
        AuthResponseDTO response = issueTokens(user);
        auditService.record("TOKEN_REFRESHED", user.getId(), "USER", user.getId().toString(), "Refresh token rotacionado");
        return response;
    }

    @Transactional
    public void logout(String refreshTokenValue) {
        String hash = jwtService.hashRefreshToken(refreshTokenValue);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            token.revoke();
            refreshTokenRepository.save(token);
            auditService.record("LOGOUT", token.getUser().getId(), "USER", token.getUser().getId().toString(),
                    "Refresh token revogado");
        });
        // Idempotente: token inexistente também resulta em 204 (não vaza existência).
    }

    private AuthResponseDTO issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshValue = jwtService.generateRefreshTokenValue();
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(jwtService.hashRefreshToken(refreshValue))
                .expiresAt(OffsetDateTime.now(ZoneOffset.UTC).plusDays(jwtService.refreshTokenDays()))
                .build();
        refreshTokenRepository.save(refreshToken);
        return AuthResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshValue)
                .tokenType("Bearer")
                .expiresIn(jwtService.accessTokenExpiresInSeconds())
                .user(UserSummaryDTO.from(user))
                .build();
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
