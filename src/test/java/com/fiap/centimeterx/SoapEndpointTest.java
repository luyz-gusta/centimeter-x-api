package com.fiap.centimeterx;

import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.CorrectionSource;
import com.fiap.centimeterx.domain.entities.GnssProduct;
import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.RoverType;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.domain.entities.UserRole;
import com.fiap.centimeterx.repositories.BaseStationRepository;
import com.fiap.centimeterx.repositories.GnssProductRepository;
import com.fiap.centimeterx.repositories.RoverRepository;
import com.fiap.centimeterx.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.noFault;
import static org.springframework.ws.test.server.ResponseMatchers.xpath;

/**
 * Teste de consumo do Web Service SOAP (Spring-WS) cobrindo uma operação de
 * consulta (GetBaseStation) e uma de processamento (ComputeCorrection), esta
 * última compartilhando a mesma regra de negócio da rota REST. Transacional para
 * isolar os dados criados.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SoapEndpointTest {

    private static final Map<String, String> NS = Map.of("gs", "http://centimeterx.fiap.com/soap");

    @Autowired
    private ApplicationContext applicationContext;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BaseStationRepository baseStationRepository;
    @Autowired
    private RoverRepository roverRepository;
    @Autowired
    private GnssProductRepository gnssProductRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockWebServiceClient client;

    @BeforeEach
    void setup() {
        client = MockWebServiceClient.createClient(applicationContext);
    }

    @Test
    void getBaseStationRetornaEstacaoPorCodigo() {
        StringSource payload = new StringSource("""
                <gs:GetBaseStationRequest xmlns:gs="http://centimeterx.fiap.com/soap">
                    <gs:code>BRAZ</gs:code>
                </gs:GetBaseStationRequest>""");

        client.sendRequest(withPayload(payload))
                .andExpect(noFault())
                .andExpect(xpath("//gs:baseStation/gs:code", NS).evaluatesTo("BRAZ"))
                .andExpect(xpath("//gs:baseStation/gs:online", NS).exists());
    }

    @Test
    void computeCorrectionPersisteSessaoViaServicoCompartilhado() {
        BaseStation braz = baseStationRepository.findByCode("BRAZ").orElseThrow();
        User owner = userRepository.save(User.builder()
                .name("Dono SOAP").email("soap@centimeterx.com")
                .passwordHash(passwordEncoder.encode("Centimeter@2026")).role(UserRole.USER).active(true).build());
        Rover rover = roverRepository.save(Rover.builder()
                .owner(owner).name("Rover SOAP").type(RoverType.DRONE).baseStation(braz).build());
        gnssProductRepository.save(GnssProduct.builder()
                .baseStation(braz).source(CorrectionSource.IGS_RAPID)
                .epoch(OffsetDateTime.now(ZoneOffset.UTC)).storageRef("SP3/BRAZ/test.sp3")
                .ingestedAt(OffsetDateTime.now(ZoneOffset.UTC)).build());

        StringSource payload = new StringSource("""
                <gs:ComputeCorrectionRequest xmlns:gs="http://centimeterx.fiap.com/soap">
                    <gs:roverId>%s</gs:roverId>
                    <gs:latitude>-15.85</gs:latitude>
                    <gs:longitude>-47.92</gs:longitude>
                </gs:ComputeCorrectionRequest>""".formatted(rover.getId()));

        client.sendRequest(withPayload(payload))
                .andExpect(noFault())
                .andExpect(xpath("//gs:session/gs:roverId", NS).evaluatesTo(rover.getId().toString()))
                .andExpect(xpath("//gs:session/gs:correctionSource", NS).evaluatesTo("IGS_RAPID"))
                .andExpect(xpath("//gs:session/gs:fixStatus", NS).exists())
                .andExpect(xpath("//gs:session/gs:horizontalAccuracyCm", NS).exists());
    }
}
