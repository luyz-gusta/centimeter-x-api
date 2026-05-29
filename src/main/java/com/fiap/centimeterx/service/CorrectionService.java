package com.fiap.centimeterx.service;

import com.fiap.centimeterx.domain.dto.session.CorrectionSessionResponseDTO;
import com.fiap.centimeterx.domain.dto.session.StartSessionRequestDTO;
import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.CorrectionSession;
import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.GnssProduct;
import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.infra.audit.AuditService;
import com.fiap.centimeterx.infra.correction.CorrectionContext;
import com.fiap.centimeterx.infra.correction.CorrectionResult;
import com.fiap.centimeterx.infra.correction.CorrectionStrategyResolver;
import com.fiap.centimeterx.infra.errors.exceptions.BusinessRuleException;
import com.fiap.centimeterx.infra.errors.exceptions.ResourceNotFoundException;
import com.fiap.centimeterx.infra.external.NasaSpaceWeatherClient;
import com.fiap.centimeterx.infra.external.SpaceWeather;
import com.fiap.centimeterx.infra.geo.GeoUtils;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.repositories.CorrectionSessionRepository;
import com.fiap.centimeterx.repositories.GnssProductRepository;
import com.fiap.centimeterx.repositories.RoverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Regra de negócio central da correção GNSS, compartilhada por REST
 * (POST /rovers/{id}/sessions) e SOAP (ComputeCorrection). Esta convergência no
 * mesmo serviço é o ponto de reutilização exigido pela arquitetura SOA.
 *
 * Fluxo do cálculo:
 *  1. localiza o produto GNSS mais recente da estação do rover (409 se não houver);
 *  2. consulta o clima espacial da NASA (com fallback nominal);
 *  3. monta o contexto (distância, satélites, Kp, constelações);
 *  4. resolve polimorficamente a estratégia pela fonte do produto e calcula;
 *  5. persiste a sessão e audita.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CorrectionService {

    private final RoverRepository roverRepository;
    private final RoverService roverService;
    private final GnssProductRepository gnssProductRepository;
    private final CorrectionSessionRepository sessionRepository;
    private final CorrectionStrategyResolver strategyResolver;
    private final NasaSpaceWeatherClient spaceWeatherClient;
    private final AuditService auditService;

    // ----- Fachada REST (com posse/anti-IDOR) -----

    @Transactional
    public CorrectionSessionResponseDTO startForOwner(UUID roverId, StartSessionRequestDTO request, User owner) {
        Rover rover = roverService.getOwnedEntity(roverId, owner);
        Double lat = request == null ? null : request.latitude();
        Double lon = request == null ? null : request.longitude();
        return CorrectionSessionResponseDTO.from(computeAndPersist(rover, lat, lon));
    }

    @Transactional(readOnly = true)
    public PageResponse<CorrectionSessionResponseDTO> history(User owner, UUID roverId,
                                                              OffsetDateTime from, OffsetDateTime to,
                                                              Pageable pageable) {
        return PageResponse.from(
                sessionRepository.search(owner, roverId, from, to, pageable),
                CorrectionSessionResponseDTO::from);
    }

    @Transactional(readOnly = true)
    public CorrectionSessionResponseDTO getForOwner(UUID id, User owner) {
        return sessionRepository.findByIdAndRover_Owner(id, owner)
                .map(CorrectionSessionResponseDTO::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Sessão", id));
    }

    // ----- Fachada SOAP (resolve o rover por id, sem escopo de usuário) -----

    @Transactional
    public CorrectionSession computeForRoverId(UUID roverId, Double latitude, Double longitude) {
        Rover rover = roverRepository.findById(roverId)
                .orElseThrow(() -> ResourceNotFoundException.of("Rover", roverId));
        return computeAndPersist(rover, latitude, longitude);
    }

    // ----- Núcleo compartilhado -----

    @Transactional
    public CorrectionSession computeAndPersist(Rover rover, Double latitude, Double longitude) {
        BaseStation station = rover.getBaseStation();

        GnssProduct product = gnssProductRepository.findFirstByBaseStationOrderByEpochDesc(station)
                .orElseThrow(() -> new BusinessRuleException(
                        "Ainda não há produto GNSS disponível para a estação " + station.getCode()
                                + ". Aguarde a próxima ingestão e tente novamente."));

        boolean hasPosition = latitude != null && longitude != null;
        double distanceKm = hasPosition
                ? GeoUtils.round1(GeoUtils.haversineKm(latitude, longitude, station.getLatitude(), station.getLongitude()))
                : 0.0;

        SpaceWeather weather = spaceWeatherClient.current();
        int satellites = computeSatellites(station.getConstellations(), weather.kp());
        String constellationLabel = String.join("+", station.getConstellations());

        CorrectionSource source = product.getSource();
        CorrectionContext context = new CorrectionContext(
                station.getCode(), distanceKm, satellites, weather.kp(), constellationLabel);
        CorrectionResult result = strategyResolver.resolve(source).compute(context);

        CorrectionSession session = sessionRepository.save(CorrectionSession.builder()
                .rover(rover)
                .baseStation(station)
                .constellation(result.constellation())
                .fixStatus(result.fixStatus())
                .horizontalAccuracyCm(result.horizontalAccuracyCm())
                .verticalAccuracyCm(result.verticalAccuracyCm())
                .satellitesUsed(result.satellitesUsed())
                .correctionSource(result.source())
                .roverLatitude(latitude)
                .roverLongitude(longitude)
                .distanceKm(hasPosition ? distanceKm : null)
                .geomagneticKp(weather.kp())
                .spaceWeatherSource(weather.source())
                .riskLevel(result.riskLevel())
                .build());

        rover.setStatus(RoverStatus.ACTIVE);
        roverRepository.save(rover);

        auditService.record("SESSION_COMPUTED", rover.getOwner().getId(), "SESSION", session.getId().toString(),
                "fix=%s hAcc=%.1fcm fonte=%s kp=%.1f risco=%s".formatted(
                        result.fixStatus(), result.horizontalAccuracyCm(), source, weather.kp(), result.riskLevel()));
        log.info("Sessão computada para rover {} (fix={}, hAcc={}cm, fonte={}, kp={}, clima={})",
                rover.getId(), result.fixStatus(), result.horizontalAccuracyCm(), source, weather.kp(), weather.source());

        return session;
    }

    /**
     * Satélites usados em função das constelações da estação, reduzido pela
     * atividade geomagnética (perda de sinal em tempestades). Determinístico.
     */
    private int computeSatellites(List<String> constellations, double kp) {
        int total = 0;
        for (String c : constellations) {
            total += switch (c.trim().toUpperCase()) {
                case "GPS" -> 8;
                case "GLONASS" -> 7;
                case "GALILEO" -> 6;
                case "BEIDOU" -> 6;
                default -> 4;
            };
        }
        int lost = (int) Math.floor(kp / 3.0);
        return Math.max(5, total - lost);
    }
}
