package com.fiap.centimeterx.infra.ingestor;

import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.GnssProduct;
import com.fiap.centimeterx.infra.audit.AuditService;
import com.fiap.centimeterx.repositories.BaseStationRepository;
import com.fiap.centimeterx.repositories.GnssProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Ingestor GNSS: worker desacoplado do caminho de request que simula a chegada
 * periódica de produtos GNSS (SP3/CLK do IGS/CDDIS) por estação. Roda no startup
 * (opcional) e em cron configurável. Só ingere para estações ONLINE: por isso um
 * rover atrelado a uma estação offline (ou antes da primeira ingestão) faz a rota
 * de sessão responder 409, conforme o contrato.
 *
 * A fonte do produto por estação é determinística (derivada do código da estação),
 * dando variedade entre estações e exercitando as diferentes estratégias de correção.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.ingestor.enabled", havingValue = "true")
public class GnssIngestor {

    private static final CorrectionSource[] ROTATION = {
            CorrectionSource.IGS_RAPID, CorrectionSource.IGS_FINAL, CorrectionSource.IGS_ULTRA,
            CorrectionSource.IGS_RAPID, CorrectionSource.BROADCAST, CorrectionSource.IGS_ULTRA
    };

    private final BaseStationRepository baseStationRepository;
    private final GnssProductRepository gnssProductRepository;
    private final AuditService auditService;

    @Value("${app.ingestor.run-on-startup}")
    private boolean runOnStartup;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        if (runOnStartup) {
            log.info("Ingestor GNSS: execução inicial no startup.");
            ingest();
        }
    }

    @Scheduled(cron = "${app.ingestor.cron}")
    public void scheduled() {
        log.debug("Ingestor GNSS: execução agendada.");
        ingest();
    }

    @Transactional
    public void ingest() {
        List<BaseStation> stations = baseStationRepository.findAll();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        int produced = 0;
        for (BaseStation station : stations) {
            if (!station.isOnline()) {
                continue;
            }
            CorrectionSource source = sourceFor(station);
            gnssProductRepository.save(GnssProduct.builder()
                    .baseStation(station)
                    .source(source)
                    .epoch(now)
                    .storageRef("SP3/%s/%s.sp3".formatted(station.getCode(), now.toEpochSecond()))
                    .ingestedAt(now)
                    .build());
            station.setLastProductUpdate(now);
            baseStationRepository.save(station);
            produced++;
        }
        log.info("Ingestor GNSS: {} produtos ingeridos para estações online.", produced);
        auditService.record("GNSS_INGESTED", null, "GNSS_PRODUCT", null,
                produced + " produtos ingeridos");
    }

    private CorrectionSource sourceFor(BaseStation station) {
        return ROTATION[Math.floorMod(station.getCode().hashCode(), ROTATION.length)];
    }
}
