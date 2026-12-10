package ar.com.aseguradora.cotizador.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base de los tests de API (03-backend §9): contexto completo, MockMvc, un único contenedor
 * PostgreSQL 16 por ejecución (singleton container) y {@link MutableClock}.
 * Antes de cada test vacía cotizaciones, pólizas y correlativos, y vuelve el reloj al 20/11/2026 10:00.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
public abstract class ApiTestBase {

    protected static final String LOGIN_PATH = "/api/auth/login";
    protected static final String ANA_EMAIL = "ana.torres@aseguradora.test";
    protected static final String DIEGO_EMAIL = "diego.sosa@aseguradora.test";
    protected static final String DEMO_PASSWORD = "Demo2026!";

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected ObjectMapper objectMapper;

    @BeforeEach
    void resetDatabaseAndClock() {
        jdbcTemplate.execute("TRUNCATE policies, quotes, number_sequences RESTART IDENTITY CASCADE");
        clock.reset();
    }

    /** Token vigente de Ana Torres (productor 1), emitido a la hora actual del {@link MutableClock}. */
    protected String obtainToken() throws Exception {
        return obtainToken(ANA_EMAIL);
    }

    /** Token vigente del productor de demo con ese email (05 §1), emitido a la hora actual del {@link MutableClock}. */
    protected String obtainToken(String email) throws Exception {
        String body = mockMvc.perform(post(LOGIN_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", DEMO_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(body).get("token").asText();
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }
}
