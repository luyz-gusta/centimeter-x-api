package com.fiap.centimeterx.service;

import com.fiap.centimeterx.domain.dto.dashboard.DashboardResponseDTO;
import com.fiap.centimeterx.domain.entities.CorrectionSession;
import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.repositories.BaseStationRepository;
import com.fiap.centimeterx.repositories.CorrectionSessionRepository;
import com.fiap.centimeterx.repositories.OccurrenceRepository;
import com.fiap.centimeterx.repositories.RoverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Monta o resumo da tela inicial a partir dos dados do usuário autenticado. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int RECENT_OCCURRENCE_DAYS = 7;

    private final RoverRepository roverRepository;
    private final BaseStationRepository baseStationRepository;
    private final CorrectionSessionRepository sessionRepository;
    private final OccurrenceRepository occurrenceRepository;

    @Transactional(readOnly = true)
    public DashboardResponseDTO get(User owner) {
        CorrectionSession last = sessionRepository.findFirstByRover_OwnerOrderByStartedAtDesc(owner).orElse(null);
        OffsetDateTime since = OffsetDateTime.now(ZoneOffset.UTC).minusDays(RECENT_OCCURRENCE_DAYS);

        return DashboardResponseDTO.builder()
                .activeRovers(roverRepository.countByOwnerAndStatus(owner, RoverStatus.ACTIVE))
                .totalRovers(roverRepository.countByOwner(owner))
                .onlineBaseStations(baseStationRepository.countByOnlineTrue())
                .lastAccuracyCm(last == null ? null : last.getHorizontalAccuracyCm())
                .lastSessionAt(last == null ? null : last.getStartedAt())
                .recentOccurrences(occurrenceRepository.countByRover_OwnerAndCreatedAtAfter(owner, since))
                .build();
    }
}
