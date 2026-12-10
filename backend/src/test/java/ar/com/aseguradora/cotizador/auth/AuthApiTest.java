package ar.com.aseguradora.cotizador.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.security.JwtService;
import ar.com.aseguradora.cotizador.support.ApiTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.ResultActions;

/** Etapa 1: autenticación (06 §2, 02-api §3, 03-backend §6.1). */
class AuthApiTest extends ApiTestBase {

    private static final String ME = "/api/auth/me";
    private static final String QUOTES = "/api/quotes";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Usuario o contraseña incorrectos";
    private static final String UNAUTHENTICATED_MESSAGE = "Sesión inválida o vencida";

    @Autowired
    private JwtService jwtService;

    @ParameterizedTest(name = "CA-AUTH-01 — email {0}")
    @ValueSource(strings = {"ana.torres@aseguradora.test", "ANA.TORRES@ASEGURADORA.TEST"})
    @DisplayName("CA-AUTH-01 — Login correcto, también con el email en mayúsculas")
    void caAuth01LoginOk(String email) throws Exception {
        login(email, DEMO_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andExpect(jsonPath("$.expiresAt").value("2026-11-20T18:00:00-03:00"))
                .andExpect(jsonPath("$.producer.id").value(1))
                .andExpect(jsonPath("$.producer.fullName").value("Ana Torres"))
                .andExpect(jsonPath("$.producer.email").value(ANA_EMAIL))
                .andExpect(jsonPath("$.producer.licenseNumber").value("12345"));
    }

    @Test
    @DisplayName("CA-AUTH-02 — Contraseña incorrecta (en minúscula): 401 INVALID_CREDENTIALS")
    void caAuth02WrongPassword() throws Exception {
        login(ANA_EMAIL, "demo2026!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value(INVALID_CREDENTIALS_MESSAGE))
                .andExpect(jsonPath("$.fields").isEmpty());
    }

    @Test
    @DisplayName("CA-AUTH-03 — Email inexistente: 401 INVALID_CREDENTIALS con el mismo mensaje que CA-AUTH-02")
    void caAuth03UnknownEmail() throws Exception {
        String wrongPasswordBody = login(ANA_EMAIL, "demo2026!")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        String unknownEmailBody = login("nadie@aseguradora.test", DEMO_PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value(INVALID_CREDENTIALS_MESSAGE))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(objectMapper.readTree(unknownEmailBody)).isEqualTo(objectMapper.readTree(wrongPasswordBody));
    }

    @Test
    @DisplayName("CA-AUTH-04 — (a) GET /api/auth/me sin Authorization: 401 UNAUTHENTICATED")
    void caAuth04aWithoutToken() throws Exception {
        expectUnauthenticated(mockMvc.perform(get(ME)));
    }

    @Test
    @DisplayName("CA-AUTH-04 — (b) Token de las 10:00 con el reloj a las 17:59:59: 200; (c) a las 18:00:01: 401 UNAUTHENTICATED")
    void caAuth04TokenExpiration() throws Exception {
        String token = obtainToken();

        clock.setInstant(OffsetDateTime.parse("2026-11-20T17:59:59-03:00"));
        mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Ana Torres"))
                .andExpect(jsonPath("$.email").value(ANA_EMAIL))
                .andExpect(jsonPath("$.licenseNumber").value("12345"));

        clock.setInstant(OffsetDateTime.parse("2026-11-20T18:00:01-03:00"));
        expectUnauthenticated(mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(token))));
    }

    @Test
    @DisplayName("CA-AUTH-04 — (a) GET /api/quotes sin Authorization: 401 UNAUTHENTICATED")
    void caAuth04aQuotesWithoutToken() throws Exception {
        expectUnauthenticated(mockMvc.perform(get(QUOTES)));
    }

    @Test
    @DisplayName("CA-AUTH-04 — GET /api/quotes: (b) token de las 10:00 con el reloj a las 17:59:59: 200; (c) a las 18:00:01: 401 UNAUTHENTICATED")
    void caAuth04QuotesTokenExpiration() throws Exception {
        String token = obtainToken();

        clock.setInstant(OffsetDateTime.parse("2026-11-20T17:59:59-03:00"));
        mockMvc.perform(get(QUOTES).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));

        clock.setInstant(OffsetDateTime.parse("2026-11-20T18:00:01-03:00"));
        expectUnauthenticated(mockMvc.perform(get(QUOTES).header(HttpHeaders.AUTHORIZATION, bearer(token))));
    }

    @Test
    @DisplayName("GET /api/auth/me devuelve el producer con el mismo formato que el login")
    void meReturnsSameProducerAsLogin() throws Exception {
        JsonNode loginBody = objectMapper.readTree(login(ANA_EMAIL, DEMO_PASSWORD)
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));

        String meBody = mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(loginBody.get("token").asText())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(objectMapper.readTree(meBody)).isEqualTo(loginBody.get("producer"));
    }

    @Test
    @DisplayName("Login sin email ni contraseña: 400 VALIDATION_ERROR con los dos campos en REQUIRED")
    void loginMissingFields() throws Exception {
        mockMvc.perform(post(LOGIN_PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Hay datos inválidos"))
                .andExpect(jsonPath("$.fields[*].field", containsInAnyOrder("email", "password")))
                .andExpect(jsonPath("$.fields[*].code", containsInAnyOrder("REQUIRED", "REQUIRED")))
                .andExpect(jsonPath("$.fields[*].message",
                        containsInAnyOrder("Completá este campo", "Completá este campo")));
    }

    @Test
    @DisplayName("Login con contraseña vacía: 400 VALIDATION_ERROR con password en REQUIRED")
    void loginBlankPassword() throws Exception {
        login(ANA_EMAIL, "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.length()").value(1))
                .andExpect(jsonPath("$.fields[0].field").value("password"))
                .andExpect(jsonPath("$.fields[0].code").value("REQUIRED"));
    }

    @Test
    @DisplayName("Token firmado con otra clave: 401 UNAUTHENTICATED")
    void tokenWithWrongSignature() throws Exception {
        SecretKeySpec otherKey = new SecretKeySpec(
                "otra-clave-que-no-es-la-del-servidor-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        Instant issuedAt = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(3600))
                .build();
        String forged = new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(otherKey))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        expectUnauthenticated(mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(forged))));
    }

    @Test
    @DisplayName("Token mal formado: 401 UNAUTHENTICATED")
    void malformedToken() throws Exception {
        expectUnauthenticated(mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer("no-es-un-jwt"))));
    }

    @Test
    @DisplayName("Token válido de un productor que no existe: 401 UNAUTHENTICATED")
    void tokenOfUnknownProducer() throws Exception {
        String token = jwtService.issue(999L, "fantasma@aseguradora.test", "Fantasma").token();

        expectUnauthenticated(mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(token))));
    }

    @Test
    @DisplayName("El login ignora un Authorization vencido y responde 200")
    void loginIgnoresExpiredBearer() throws Exception {
        String token = obtainToken();
        clock.setInstant(OffsetDateTime.parse("2026-11-21T10:00:00-03:00"));

        mockMvc.perform(post(LOGIN_PATH).contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .content(loginJson(ANA_EMAIL, DEMO_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").value("2026-11-21T18:00:00-03:00"));
    }

    @Test
    @DisplayName("GET /api/auth/login: 405 METHOD_NOT_ALLOWED")
    void loginWithGetIsMethodNotAllowed() throws Exception {
        mockMvc.perform(get(LOGIN_PATH))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("Operación no permitida"));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post(LOGIN_PATH).contentType(MediaType.APPLICATION_JSON).content(loginJson(email, password)));
    }

    private String loginJson(String email, String password) throws Exception {
        return objectMapper.writeValueAsString(new LoginRequest(email, password));
    }

    private static void expectUnauthenticated(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value(UNAUTHENTICATED_MESSAGE))
                .andExpect(jsonPath("$.fields").isArray())
                .andExpect(jsonPath("$.fields").isEmpty());
    }
}
