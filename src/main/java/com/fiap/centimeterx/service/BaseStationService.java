package com.fiap.centimeterx.service;

import com.fiap.centimeterx.domain.dto.basestation.BaseStationDetailResponseDTO;
import com.fiap.centimeterx.domain.dto.basestation.BaseStationResponseDTO;
import com.fiap.centimeterx.domain.dto.basestation.CreateBaseStationRequestDTO;
import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.infra.audit.AuditService;
import com.fiap.centimeterx.infra.errors.exceptions.DuplicateResourceException;
import com.fiap.centimeterx.infra.errors.exceptions.ResourceNotFoundException;
import com.fiap.centimeterx.infra.geo.GeoUtils;
import com.fiap.centimeterx.repositories.BaseStationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Catálogo de estações-base GNSS. É leitura compartilhada entre usuários (não há
 * filtro por dono): estações são um recurso público da plataforma.
 */
@Service
@RequiredArgsConstructor
public class BaseStationService {

    private final BaseStationRepository baseStationRepository;
    private final AuditService auditService;

    /** Cadastra uma estação-base (operação de ADMIN). 409 se o código já existir. */
    @Transactional
    public BaseStationDetailResponseDTO create(CreateBaseStationRequestDTO request, User admin) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (baseStationRepository.findByCode(code).isPresent()) {
            throw DuplicateResourceException.of("Estação-base", "código", code);
        }
        BaseStation station = BaseStation.builder()
                .code(code)
                .name(request.name().trim())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .online(request.online() == null || request.online())
                .constellations(new ArrayList<>(request.constellations()))
                .build();
        station = baseStationRepository.save(station);
        auditService.record("BASE_STATION_CREATED", admin.getId(), "BASE_STATION", station.getId().toString(),
                "Estação " + code + " cadastrada");
        return BaseStationDetailResponseDTO.from(station);
    }

    /** Lista estações; se lat/lon forem informados, ordena por proximidade. */
    @Transactional(readOnly = true)
    public List<BaseStationResponseDTO> list(Double lat, Double lon) {
        List<BaseStation> stations = baseStationRepository.findAll();
        if (lat != null && lon != null) {
            stations = stations.stream()
                    .sorted(Comparator.comparingDouble(
                            s -> GeoUtils.haversineKm(lat, lon, s.getLatitude(), s.getLongitude())))
                    .toList();
        } else {
            stations = stations.stream()
                    .sorted(Comparator.comparing(BaseStation::getCode))
                    .toList();
        }
        return stations.stream().map(BaseStationResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public BaseStationDetailResponseDTO getDetail(UUID id) {
        return BaseStationDetailResponseDTO.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public BaseStation getEntity(UUID id) {
        return baseStationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Estação-base", id));
    }

    @Transactional(readOnly = true)
    public BaseStation getByCode(String code) {
        return baseStationRepository.findByCode(code)
                .orElseThrow(() -> ResourceNotFoundException.of("Estação-base", code));
    }

    /** Entidades de estação-base (usado pela camada SOAP, que reaproveita este service). */
    @Transactional(readOnly = true)
    public List<BaseStation> listEntities(boolean onlineOnly) {
        List<BaseStation> all = baseStationRepository.findAll().stream()
                .sorted(Comparator.comparing(BaseStation::getCode))
                .toList();
        if (onlineOnly) {
            return all.stream().filter(BaseStation::isOnline).toList();
        }
        return all;
    }
}
