package com.fiap.centimeterx.service;

import com.fiap.centimeterx.domain.dto.rover.BaseStationRefDTO;
import com.fiap.centimeterx.domain.dto.rover.CreateRoverRequestDTO;
import com.fiap.centimeterx.domain.dto.rover.RoverDetailDTO;
import com.fiap.centimeterx.domain.dto.rover.RoverListItemDTO;
import com.fiap.centimeterx.domain.dto.rover.UpdateRoverRequestDTO;
import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.CorrectionSession;
import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.infra.audit.AuditService;
import com.fiap.centimeterx.infra.errors.exceptions.ResourceNotFoundException;
import com.fiap.centimeterx.infra.geo.GeoUtils;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.repositories.CorrectionSessionRepository;
import com.fiap.centimeterx.repositories.OccurrenceRepository;
import com.fiap.centimeterx.repositories.RoverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * Regras de rover. Toda operação por id filtra pelo dono (anti-IDOR): recurso de
 * outro usuário resulta em 404, nunca 403, para não revelar sua existência.
 */
@Service
@RequiredArgsConstructor
public class RoverService {

    private final RoverRepository roverRepository;
    private final CorrectionSessionRepository sessionRepository;
    private final OccurrenceRepository occurrenceRepository;
    private final BaseStationService baseStationService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public PageResponse<RoverListItemDTO> list(User owner, String search, Pageable pageable) {
        Page<Rover> page = StringUtils.hasText(search)
                ? roverRepository.findByOwnerAndNameContainingIgnoreCase(owner, search.trim(), pageable)
                : roverRepository.findByOwner(owner, pageable);
        return PageResponse.from(page, this::toListItem);
    }

    @Transactional(readOnly = true)
    public RoverDetailDTO get(UUID id, User owner) {
        return toDetail(getOwnedEntity(id, owner));
    }

    @Transactional
    public RoverDetailDTO create(CreateRoverRequestDTO request, User owner) {
        BaseStation station = baseStationService.getEntity(request.baseStationId());
        Rover rover = Rover.builder()
                .owner(owner)
                .name(request.name().trim())
                .type(request.type())
                .status(RoverStatus.IDLE)
                .baseStation(station)
                .build();
        rover = roverRepository.save(rover);
        auditService.record("ROVER_CREATED", owner.getId(), "ROVER", rover.getId().toString(),
                "Rover '" + rover.getName() + "' criado");
        return toDetail(rover);
    }

    @Transactional
    public RoverDetailDTO update(UUID id, UpdateRoverRequestDTO request, User owner) {
        Rover rover = getOwnedEntity(id, owner);
        BaseStation station = baseStationService.getEntity(request.baseStationId());
        rover.setName(request.name().trim());
        rover.setType(request.type());
        rover.setBaseStation(station);
        rover = roverRepository.save(rover);
        auditService.record("ROVER_UPDATED", owner.getId(), "ROVER", rover.getId().toString(),
                "Rover atualizado");
        return toDetail(rover);
    }

    @Transactional
    public void delete(UUID id, User owner) {
        Rover rover = getOwnedEntity(id, owner);
        occurrenceRepository.deleteByRover(rover);
        sessionRepository.deleteByRover(rover);
        roverRepository.delete(rover);
        auditService.record("ROVER_DELETED", owner.getId(), "ROVER", id.toString(), "Rover removido");
    }

    /** Carrega o rover garantindo a posse pelo usuário; 404 caso contrário. */
    @Transactional(readOnly = true)
    public Rover getOwnedEntity(UUID id, User owner) {
        return roverRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> ResourceNotFoundException.of("Rover", id));
    }

    // ----- Mapeamento para DTO -----

    private RoverListItemDTO toListItem(Rover rover) {
        CorrectionSession last = sessionRepository.findFirstByRoverOrderByStartedAtDesc(rover).orElse(null);
        return RoverListItemDTO.builder()
                .id(rover.getId())
                .name(rover.getName())
                .type(rover.getType())
                .status(rover.getStatus())
                .baseStationId(rover.getBaseStation().getId())
                .lastAccuracyCm(last == null ? null : last.getHorizontalAccuracyCm())
                .lastSessionAt(last == null ? null : last.getStartedAt())
                .build();
    }

    private RoverDetailDTO toDetail(Rover rover) {
        CorrectionSession last = sessionRepository.findFirstByRoverOrderByStartedAtDesc(rover).orElse(null);
        BaseStation station = rover.getBaseStation();

        Double distanceKm = null;
        if (last != null && last.getRoverLatitude() != null && last.getRoverLongitude() != null) {
            distanceKm = GeoUtils.round1(GeoUtils.haversineKm(
                    last.getRoverLatitude(), last.getRoverLongitude(),
                    station.getLatitude(), station.getLongitude()));
        }

        BaseStationRefDTO stationRef = BaseStationRefDTO.builder()
                .id(station.getId())
                .code(station.getCode())
                .name(station.getName())
                .latitude(station.getLatitude())
                .longitude(station.getLongitude())
                .distanceKm(distanceKm)
                .build();

        return RoverDetailDTO.builder()
                .id(rover.getId())
                .name(rover.getName())
                .type(rover.getType())
                .status(rover.getStatus())
                .baseStation(stationRef)
                .lastAccuracyCm(last == null ? null : last.getHorizontalAccuracyCm())
                .latitude(last == null ? null : last.getRoverLatitude())
                .longitude(last == null ? null : last.getRoverLongitude())
                .createdAt(rover.getCreatedAt())
                .build();
    }
}
