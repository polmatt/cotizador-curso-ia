package ar.com.aseguradora.cotizador;

import static org.assertj.core.api.Assertions.assertThat;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Etapa 0: Flyway aplica V1–V4 y los datos de test (01-modelo §4, 05-datos-iniciales). */
class FlywayMigrationsTest extends ApiTestBase {

    private static final String DEMO_PASSWORD = "Demo2026!";

    @Test
    @DisplayName("Flyway aplica V1 a V4 y los datos de test V1000, todas con éxito")
    void appliesAllMigrations() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class);
        assertThat(versions).containsExactly("1", "2", "3", "4", "1000");
    }

    @ParameterizedTest(name = "{0}: {1} filas")
    @DisplayName("La cantidad de filas de cada tabla coincide con 05-datos-iniciales")
    @CsvSource({
        "producers, 2",
        "customers, 9",
        "zones, 7",
        "locations, 10",
        "plans, 3",
        "usage_types, 7",
        "usage_type_vehicle_types, 17",
        "vehicle_age_factors, 4",
        "driver_age_factors, 5",
        "tariff_parameters, 2",
        "brands, 10",
        "vehicle_models, 24",
        "vehicle_versions, 49",
        "vehicle_valuations, 48",
        "quotes, 0",
        "policies, 0",
        "number_sequences, 0",
    })
    void rowCounts(String table, int expected) {
        Integer count = jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
        assertThat(count).isEqualTo(expected);
    }

    @Test
    @DisplayName("El password_hash de los dos productores es BCrypt costo 10 y verifica la contraseña de demo")
    void producerPasswordsAreBcrypt() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);
        List<Map<String, Object>> producers = jdbcTemplate.queryForList(
                "SELECT email, password_hash FROM producers ORDER BY id");

        assertThat(producers).extracting(row -> row.get("email"))
                .containsExactly("ana.torres@aseguradora.test", "diego.sosa@aseguradora.test");
        assertThat(producers).allSatisfy(row -> {
            String hash = (String) row.get("password_hash");
            assertThat(hash).startsWith("$2a$10$");
            assertThat(encoder.matches(DEMO_PASSWORD, hash)).isTrue();
        });
    }

    @Test
    @DisplayName("La contraseña de demo en claro no aparece en ningún script SQL")
    void plainPasswordNotInSql() throws IOException {
        Resource[] scripts = new PathMatchingResourcePatternResolver().getResources("classpath*:db/**/*.sql");
        assertThat(scripts).isNotEmpty();
        for (Resource script : scripts) {
            assertThat(script.getContentAsString(StandardCharsets.UTF_8))
                    .as(script.getFilename())
                    .doesNotContain(DEMO_PASSWORD);
        }
    }

    @Test
    @DisplayName("Valores de muestra: valuación de la versión 6, factor de ZONA_7, empresa por CUIT y tarifas")
    void spotChecks() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT value_0km FROM vehicle_valuations WHERE version_id = 6", BigDecimal.class))
                .isEqualByComparingTo("20700000.00");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT factor FROM zones WHERE code = 'ZONA_7'", BigDecimal.class))
                .isEqualTo(new BigDecimal("0.9500"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT customer_type FROM customers WHERE document_type = 'CUIT' AND document_number = '30712345671'",
                String.class))
                .isEqualTo("COMPANY");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT value FROM tariff_parameters WHERE key = 'TAX_RATE'", BigDecimal.class))
                .isEqualTo(new BigDecimal("0.2100"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT monthly_rate FROM plans WHERE code = 'THIRD_PARTY_FULL'", BigDecimal.class))
                .isEqualTo(new BigDecimal("0.0025"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT available_from_year FROM vehicle_models WHERE id = 16", Integer.class))
                .isEqualTo(2022);
    }

    @Test
    @DisplayName("Datos de test: clientes 901 a 903 y versión 901 sin valuación")
    void testData() {
        assertThat(jdbcTemplate.queryForList(
                "SELECT document_number FROM customers WHERE id >= 901 ORDER BY id", String.class))
                .containsExactly("44987654", "45123456", "20111222");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT zone_code FROM customers c JOIN locations l ON l.id = c.location_id WHERE c.id = 903",
                String.class))
                .isEqualTo("ZONA_6");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT name FROM vehicle_versions WHERE id = 901", String.class))
                .isEqualTo("XLS (sin valuación)");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM vehicle_valuations WHERE version_id = 901", Integer.class))
                .isZero();
    }

    @ParameterizedTest(name = "{0}: próximo id {1}")
    @DisplayName("Las identidades quedan reiniciadas por encima del máximo id cargado")
    @CsvSource({
        "producers, 3",
        "customers, 904",
        "locations, 11",
        "brands, 11",
        "vehicle_models, 25",
        "vehicle_versions, 902",
        "vehicle_age_factors, 5",
        "driver_age_factors, 6",
    })
    void identitiesRestarted(String table, long expectedNext) {
        String sequence = jdbcTemplate.queryForObject(
                "SELECT pg_get_serial_sequence(?, 'id')", String.class, table);
        Map<String, Object> state = jdbcTemplate.queryForMap("SELECT last_value, is_called FROM " + sequence);
        long next = ((Number) state.get("last_value")).longValue() + (Boolean.TRUE.equals(state.get("is_called")) ? 1 : 0);
        assertThat(next).isEqualTo(expectedNext);
    }
}
