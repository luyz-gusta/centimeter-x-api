package com.fiap.centimeterx.infra.external;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Cliente da API pública da NASA (DONKI, tempestades geomagnéticas GST). A
 * atividade ionosférica afeta a precisão GNSS, então o índice Kp obtido aqui
 * alimenta o cálculo da correção (mais atividade degrada a acurácia).
 *
 * Robustez (requisito de integração externa):
 *  - timeout curto;
 *  - cache em memória (TTL) para não consultar a NASA a cada sessão;
 *  - fallback gracioso para atividade nominal se a NASA falhar ou estiver desabilitada.
 *
 * A chave vem de NASA_API_KEY (DEMO_KEY por padrão).
 */
@Slf4j
@Component
public class NasaSpaceWeatherClient {

    private static final double NOMINAL_KP = 2.0;
    private static final double QUIET_KP = 1.3;
    private static final Duration CACHE_TTL = Duration.ofMinutes(15);
    private static final int WINDOW_DAYS = 30;

    @Value("${integrations.nasa.enabled}")
    private boolean enabled;
    @Value("${integrations.nasa.base-url}")
    private String baseUrl;
    @Value("${integrations.nasa.api-key}")
    private String apiKey;
    @Value("${integrations.nasa.timeout-seconds}")
    private int timeoutSeconds;

    private RestClient restClient;
    private volatile SpaceWeather cached;
    private volatile Instant cachedAt;

    @PostConstruct
    void init() {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(timeoutSeconds))
                .withReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.restClient = RestClient.builder()
                .requestFactory(ClientHttpRequestFactories.get(settings))
                .build();
        log.info("NasaSpaceWeatherClient inicializado. Habilitado: {}, base-url: {}", enabled, baseUrl);
    }

    /** Condição atual de clima espacial, com cache e fallback. Nunca lança exceção. */
    public synchronized SpaceWeather current() {
        if (!enabled) {
            return SpaceWeather.fallback(NOMINAL_KP, "Integração NASA desabilitada; usando atividade nominal.");
        }
        if (cached != null && cachedAt != null && Duration.between(cachedAt, Instant.now()).compareTo(CACHE_TTL) < 0) {
            return cached;
        }
        SpaceWeather fresh = fetch();
        cached = fresh;
        cachedAt = Instant.now();
        return fresh;
    }

    private SpaceWeather fetch() {
        try {
            LocalDate end = LocalDate.now(ZoneOffset.UTC);
            LocalDate start = end.minusDays(WINDOW_DAYS);
            String url = UriComponentsBuilder.fromHttpUrl(baseUrl + "/GST")
                    .queryParam("startDate", start)
                    .queryParam("endDate", end)
                    .queryParam("api_key", apiKey)
                    .toUriString();

            JsonNode body = restClient.get().uri(url).retrieve().body(JsonNode.class);
            return parse(body);
        } catch (Exception e) {
            log.warn("Falha ao consultar a NASA DONKI ({}); usando atividade nominal.", e.getMessage());
            return SpaceWeather.fallback(NOMINAL_KP, "NASA indisponível; atividade nominal assumida.");
        }
    }

    private SpaceWeather parse(JsonNode body) {
        if (body == null || !body.isArray() || body.isEmpty()) {
            return new SpaceWeather(QUIET_KP, SpaceWeather.SOURCE_NASA,
                    "Sem tempestades geomagnéticas nos últimos " + WINDOW_DAYS + " dias (condição calma).");
        }
        double maxKp = 0.0;
        for (JsonNode storm : body) {
            JsonNode allKp = storm.get("allKpIndex");
            if (allKp != null && allKp.isArray()) {
                for (JsonNode kpEntry : allKp) {
                    JsonNode kp = kpEntry.get("kpIndex");
                    if (kp != null && kp.isNumber()) {
                        maxKp = Math.max(maxKp, kp.asDouble());
                    }
                }
            }
        }
        if (maxKp <= 0.0) {
            return new SpaceWeather(QUIET_KP, SpaceWeather.SOURCE_NASA,
                    "Tempestades sem índice Kp utilizável; condição calma assumida.");
        }
        double kp = Math.min(9.0, maxKp);
        return new SpaceWeather(kp, SpaceWeather.SOURCE_NASA,
                "Kp máximo de " + kp + " observado pela NASA DONKI nos últimos " + WINDOW_DAYS + " dias.");
    }
}
