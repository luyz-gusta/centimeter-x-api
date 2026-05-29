package com.fiap.centimeterx.infra.security;

import com.fiap.centimeterx.domain.entities.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;

/**
 * Geração e validação de tokens JWT (access) e geração/hash de refresh tokens.
 *
 * Validação no boot: a aplicação não sobe se o segredo for vazio ou tiver menos
 * de 64 caracteres (Cybersecurity, frente Transporte e Segredos).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties props;
    private SecretKey signingKey;
    private final SecureRandom random = new SecureRandom();

    @PostConstruct
    void init() {
        if (props.getSecret() == null || props.getSecret().length() < 64) {
            throw new IllegalStateException(
                    "JWT_SECRET é obrigatório e deve ter pelo menos 64 caracteres. "
                            + "Defina a variável de ambiente JWT_SECRET com um valor aleatório forte.");
        }
        this.signingKey = Keys.hmacShaKeyFor(props.getSecret().getBytes(StandardCharsets.UTF_8));
        log.info("JwtService inicializado. Issuer: {}, access: {} min, refresh: {} dias",
                props.getIssuer(), props.getAccessTokenMinutes(), props.getRefreshTokenDays());
    }

    /** Gera o access token assinado, com claims de e-mail e papel. */
    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(accessTokenExpiresInSeconds());
        return Jwts.builder()
                .subject(user.getId().toString())
                .issuer(props.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .signWith(signingKey)
                .compact();
    }

    public long accessTokenExpiresInSeconds() {
        return props.getAccessTokenMinutes() * 60L;
    }

    public long refreshTokenDays() {
        return props.getRefreshTokenDays();
    }

    /** Valida assinatura e issuer e devolve as claims; lança JwtException se inválido. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(props.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Gera um valor opaco de refresh token (alta entropia, base64 url-safe). */
    public String generateRefreshTokenValue() {
        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Hash SHA-256 do refresh token para persistência (nunca em claro). */
    public String hashRefreshToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao calcular hash do refresh token", e);
        }
    }
}
