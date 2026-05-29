package com.fiap.centimeterx.infra.seed;

import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.CorrectionSession;
import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.FixStatus;
import com.fiap.centimeterx.domain.entities.Occurrence;
import com.fiap.centimeterx.domain.entities.OccurrenceType;
import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.RoverType;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.domain.entities.UserRole;
import com.fiap.centimeterx.infra.geo.GeoUtils;
import com.fiap.centimeterx.repositories.BaseStationRepository;
import com.fiap.centimeterx.repositories.CorrectionSessionRepository;
import com.fiap.centimeterx.repositories.OccurrenceRepository;
import com.fiap.centimeterx.repositories.RoverRepository;
import com.fiap.centimeterx.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Popula dados de demonstração para o avaliador (contas, rovers, sessões e
 * ocorrências). As estações IGS reais já vêm da migração V2. Idempotente: não
 * faz nada se já houver usuários. Ativado por {@code app.seed.enabled=true}.
 *
 * A senha padrão vem de configuração e não é versionada em claro no código.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BaseStationRepository baseStationRepository;
    private final RoverRepository roverRepository;
    private final CorrectionSessionRepository sessionRepository;
    private final OccurrenceRepository occurrenceRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-password}")
    private String demoPassword;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Seed ignorado: já existem usuários cadastrados.");
            return;
        }
        log.info("Iniciando seed de demonstração...");

        String hash = passwordEncoder.encode(demoPassword);
        User admin = userRepository.save(User.builder()
                .name("Administradora Centimeter-X").email("admin@centimeterx.com")
                .passwordHash(hash).role(UserRole.ADMIN).active(true).build());
        User operador = userRepository.save(User.builder()
                .name("Operador de Campo").email("operador@centimeterx.com")
                .passwordHash(hash).role(UserRole.USER).active(true).build());

        List<BaseStation> stations = baseStationRepository.findAll();
        BaseStation braz = byCode(stations, "BRAZ");
        BaseStation chpi = byCode(stations, "CHPI");
        BaseStation ufpr = byCode(stations, "UFPR");

        Rover trator = roverRepository.save(Rover.builder()
                .owner(operador).name("Trator John Deere 01").type(RoverType.AGRICULTURAL)
                .status(RoverStatus.ACTIVE).baseStation(braz).build());
        Rover drone = roverRepository.save(Rover.builder()
                .owner(operador).name("Drone Mapper 02").type(RoverType.DRONE)
                .status(RoverStatus.IDLE).baseStation(chpi).build());
        Rover veiculo = roverRepository.save(Rover.builder()
                .owner(operador).name("Veículo Autônomo 03").type(RoverType.AUTONOMOUS_VEHICLE)
                .status(RoverStatus.ACTIVE).baseStation(braz).build());
        roverRepository.save(Rover.builder()
                .owner(operador).name("Estação Topográfica 04").type(RoverType.SURVEY)
                .status(RoverStatus.OFFLINE).baseStation(ufpr).build());

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        seedSession(trator, braz, FixStatus.FIX, 1.8, 3.2, 14, CorrectionSource.IGS_RAPID, "GPS+GALILEO",
                2.1, "LOW", now.minusMinutes(20));
        seedSession(trator, braz, FixStatus.FIX, 2.4, 4.1, 12, CorrectionSource.IGS_FINAL, "GPS+GALILEO",
                3.0, "LOW", now.minusHours(3));
        seedSession(veiculo, braz, FixStatus.FLOAT, 18.5, 27.0, 9, CorrectionSource.BROADCAST, "GPS",
                5.4, "MODERATE", now.minusMinutes(45));

        occurrenceRepository.save(Occurrence.builder()
                .rover(trator).type(OccurrenceType.SIGNAL_LOSS)
                .description("Perda de fix próximo à mata ciliar")
                .latitude(braz.getLatitude() + 0.01).longitude(braz.getLongitude() - 0.01)
                .createdAt(now.minusMinutes(30)).build());
        occurrenceRepository.save(Occurrence.builder()
                .rover(drone).type(OccurrenceType.OBSTRUCTION)
                .description("Obstrução parcial do céu por silo")
                .latitude(chpi.getLatitude() - 0.02).longitude(chpi.getLongitude() + 0.015)
                .createdAt(now.minusHours(2)).build());

        log.info("Seed concluído: {} usuários, {} rovers, {} sessões, {} ocorrências, {} estações.",
                userRepository.count(), roverRepository.count(), sessionRepository.count(),
                occurrenceRepository.count(), stations.size());
        log.info("Contas demo: admin@centimeterx.com / operador@centimeterx.com (senha em app.seed.demo-password). Admin id={}",
                admin.getId());
    }

    private void seedSession(Rover rover, BaseStation station, FixStatus fix, double hAcc, double vAcc,
                             int sats, CorrectionSource source, String constellation, double kp,
                             String risk, OffsetDateTime startedAt) {
        double roverLat = station.getLatitude() + 0.05;
        double roverLon = station.getLongitude() + 0.05;
        double distance = GeoUtils.round1(GeoUtils.haversineKm(
                roverLat, roverLon, station.getLatitude(), station.getLongitude()));
        sessionRepository.save(CorrectionSession.builder()
                .rover(rover).baseStation(station).constellation(constellation)
                .fixStatus(fix).horizontalAccuracyCm(hAcc).verticalAccuracyCm(vAcc)
                .satellitesUsed(sats).correctionSource(source)
                .roverLatitude(roverLat).roverLongitude(roverLon).distanceKm(distance)
                .geomagneticKp(kp).spaceWeatherSource("NOMINAL_FALLBACK").riskLevel(risk)
                .startedAt(startedAt).build());
    }

    private BaseStation byCode(List<BaseStation> stations, String code) {
        return stations.stream().filter(s -> s.getCode().equals(code)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Estação " + code + " ausente no seed (V2)"));
    }
}
