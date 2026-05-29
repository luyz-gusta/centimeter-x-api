package com.fiap.centimeterx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.domain.entities.UserRole;
import com.fiap.centimeterx.repositories.UserRepository;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração REST do fluxo completo: autenticação, RBAC, ownership
 * (anti-IDOR), validações, regra de 409 em sessão sem produto GNSS e upload
 * multipart seguro (magic bytes). Roda no perfil "test" (H2 em memória).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiFlowTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String EMAIL = "fluxo@centimeterx.com";
    private static final String PASS = "Centimeter@2026";
    private static String accessToken;
    private static String refreshToken;
    private static String intrusoToken;
    private static String adminToken;
    private static String roverId;
    private static String brazId;

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    @Order(1)
    void registraUsuario() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Operador Fluxo","email":"%s","password":"%s"}""".formatted(EMAIL, PASS)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    @Order(2)
    void registroDuplicadoRetorna409() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Outro","email":"%s","password":"%s"}""".formatted(EMAIL, PASS)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @Order(3)
    void registroInvalidoRetorna400ComFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"X","email":"naoeemail","password":"123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    @Order(4)
    void loginRetornaTokens() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}""".formatted(EMAIL, PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        JsonNode body = json(result);
        accessToken = body.get("accessToken").asText();
        refreshToken = body.get("refreshToken").asText();
        assertThat(accessToken).isNotBlank();
    }

    @Test
    @Order(5)
    void meSemTokenRetorna401() throws Exception {
        mockMvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @Order(6)
    void meComTokenRetornaUsuario() throws Exception {
        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    @Order(7)
    void listaEstacoesBaseDoCatalogo() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/base-stations")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = json(result);
        assertThat(arr.isArray()).isTrue();
        for (JsonNode s : arr) {
            if ("BRAZ".equals(s.get("code").asText())) {
                brazId = s.get("id").asText();
            }
        }
        assertThat(brazId).isNotBlank();
    }

    @Test
    @Order(8)
    void criaRover() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/rovers").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .content("""
                                {"name":"Trator Teste","type":"AGRICULTURAL","baseStationId":"%s"}""".formatted(brazId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("AGRICULTURAL"))
                .andReturn();
        roverId = json(result).get("id").asText();
    }

    @Test
    @Order(9)
    void atualizaRover() throws Exception {
        mockMvc.perform(put("/api/v1/rovers/" + roverId).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .content("""
                                {"name":"Trator Renomeado","type":"SURVEY","baseStationId":"%s"}""".formatted(brazId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Trator Renomeado"))
                .andExpect(jsonPath("$.type").value("SURVEY"));
    }

    @Test
    @Order(10)
    void sessaoSemProdutoGnssRetorna409() throws Exception {
        // No perfil de teste o ingestor está desligado, então nenhuma estação tem produto.
        mockMvc.perform(post("/api/v1/rovers/" + roverId + "/sessions")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @Order(11)
    void antiIdorOutroUsuarioNaoVeRover() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Intruso","email":"intruso@centimeterx.com","password":"%s"}""".formatted(PASS)));
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"intruso@centimeterx.com","password":"%s"}""".formatted(PASS)))
                .andReturn();
        intrusoToken = json(login).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/rovers/" + roverId).header("Authorization", "Bearer " + intrusoToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(12)
    void rbacUsuarioComumNaoAcessaRotaAdmin() throws Exception {
        mockMvc.perform(post("/api/v1/admin/base-stations").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .content("""
                                {"code":"NEGA","name":"Negada","latitude":-10,"longitude":-50,"constellations":["GPS"]}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(13)
    void rbacAdminCriaEstacao() throws Exception {
        // Cria um ADMIN diretamente (o registro público só cria USER).
        userRepository.save(User.builder()
                .name("Admin Teste").email("admin@centimeterx-test.com")
                .passwordHash(passwordEncoder.encode(PASS)).role(UserRole.ADMIN).active(true).build());
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@centimeterx-test.com","password":"%s"}""".formatted(PASS)))
                .andReturn();
        adminToken = json(login).get("accessToken").asText();

        mockMvc.perform(post("/api/v1/admin/base-stations").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content("""
                                {"code":"TST1","name":"Estação Teste","latitude":-12.0,"longitude":-49.0,"constellations":["GPS","GALILEO"]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("TST1"));
    }

    @Test
    @Order(14)
    void refreshRotacionaToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}""".formatted(refreshToken)))
                .andExpect(status().isOk())
                .andReturn();
        String novoRefresh = json(result).get("refreshToken").asText();
        assertThat(novoRefresh).isNotEqualTo(refreshToken);

        // O refresh antigo foi revogado pela rotação.
        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}""".formatted(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(15)
    void uploadOcorrenciaComPngValido() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x01, 0x02, 0x03};
        MockMultipartFile data = new MockMultipartFile("data", "", "application/json",
                ("""
                        {"roverId":"%s","type":"SIGNAL_LOSS","description":"teste","latitude":-15.9,"longitude":-47.9}"""
                        .formatted(roverId)).getBytes());
        MockMultipartFile photo = new MockMultipartFile("photo", "foto.png", "image/png", png);

        mockMvc.perform(multipart("/api/v1/occurrences").file(data).file(photo)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.photoUrl").exists());
    }

    @Test
    @Order(16)
    void uploadOcorrenciaComConteudoNaoImagemRetorna400() throws Exception {
        byte[] naoImagem = "isto nao e uma imagem".getBytes();
        MockMultipartFile data = new MockMultipartFile("data", "", "application/json",
                ("""
                        {"roverId":"%s","type":"OTHER","description":"x","latitude":-15.9,"longitude":-47.9}"""
                        .formatted(roverId)).getBytes());
        MockMultipartFile photo = new MockMultipartFile("photo", "fake.png", "image/png", naoImagem);

        mockMvc.perform(multipart("/api/v1/occurrences").file(data).file(photo)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isBadRequest());
    }
}
