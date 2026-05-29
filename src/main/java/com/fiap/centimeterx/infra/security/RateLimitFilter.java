package com.fiap.centimeterx.infra.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fiap.centimeterx.infra.errors.ApiError;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting por IP usando Bucket4j em memória. Aplica um limite agressivo
 * às rotas de autenticação (/auth/login, /auth/register, /auth/refresh), que são
 * alvo de força bruta, e um limite global mais alto às demais rotas.
 * Excedido o limite, responde 429 no formato padrão de erro do contrato.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;

    @Value("${security.rate-limit.default-capacity}")
    private int defaultCapacity;
    @Value("${security.rate-limit.default-refill-tokens}")
    private int defaultRefillTokens;
    @Value("${security.rate-limit.default-refill-minutes}")
    private int defaultRefillMinutes;

    @Value("${security.rate-limit.auth-capacity}")
    private int authCapacity;
    @Value("${security.rate-limit.auth-refill-tokens}")
    private int authRefillTokens;
    @Value("${security.rate-limit.auth-refill-minutes}")
    private int authRefillMinutes;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String scope = scopeFor(path);
        String key = clientIp(request) + "::" + scope;
        Bucket bucket = buckets.computeIfAbsent(key, k -> newBucket(scope));

        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            log.warn("Rate limit excedido para {} em {}", clientIp(request), path);
            writeTooManyRequests(request, response);
        }
    }

    private String scopeFor(String path) {
        if (path.contains("/auth/login") || path.contains("/auth/register") || path.contains("/auth/refresh")) {
            return "auth";
        }
        return "default";
    }

    private Bucket newBucket(String scope) {
        Bandwidth limit = "auth".equals(scope)
                ? bandwidth(authCapacity, authRefillTokens, authRefillMinutes)
                : bandwidth(defaultCapacity, defaultRefillTokens, defaultRefillMinutes);
        return Bucket.builder().addLimit(limit).build();
    }

    private Bandwidth bandwidth(int capacity, int refillTokens, int refillMinutes) {
        return Bandwidth.builder()
                .capacity(capacity)
                .refillIntervally(refillTokens, Duration.ofMinutes(refillMinutes))
                .build();
    }

    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeTooManyRequests(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ApiError body = ApiError.builder()
                .timestamp(OffsetDateTime.now(ZoneOffset.UTC))
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .error(HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase())
                .message("Muitas requisições. Aguarde antes de tentar novamente.")
                .path(request.getRequestURI())
                .build();
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Retry-After", "60");
        objectMapper.writeValue(response.getWriter(), body);
    }
}
