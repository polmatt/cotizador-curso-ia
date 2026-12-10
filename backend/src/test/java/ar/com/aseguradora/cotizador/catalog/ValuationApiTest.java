package ar.com.aseguradora.cotizador.catalog;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** Etapa 3: {@code GET /api/valuations} (06 §4 y §5, 02-api §5, 03-backend §5.1). Autenticado como Ana Torres. */
class ValuationApiTest extends ApiTestBase {

    private static final String VALUATIONS = "/api/valuations";
    private static final String VEHICLE_NOT_AVAILABLE_JSON = """
            {
              "code": "VEHICLE_NOT_AVAILABLE",
              "message": "El vehículo no está disponible para el tipo y año elegidos",
              "fields": []
            }
            """;

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = obtainToken();
    }

    @Test
    @DisplayName("CA-VEH-08 — (a) versionId=7 (Polo, disponible desde 2018) y year=2017: 422 VEHICLE_NOT_AVAILABLE")
    void caVeh08aModelNotAvailableThatYear() throws Exception {
        valuation("7", "2017")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VEHICLE_NOT_AVAILABLE"))
                .andExpect(content().json(VEHICLE_NOT_AVAILABLE_JSON, true));
    }

    @Test
    @DisplayName("CA-SUM-01 — Gol Base 2018 (Ejemplo 1): 8 años, 0 km 18000000.00, sugerido 10800000.00, rango 8640000.00–12960000.00")
    void caSum01Example1() throws Exception {
        valuation("5", "2018")
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "versionId": 5,
                          "year": 2018,
                          "vehicleAge": 8,
                          "value0km": 18000000.00,
                          "suggestedAmount": 10800000.00,
                          "minAmount": 8640000.00,
                          "maxAmount": 12960000.00
                        }
                        """, true))
                .andExpect(content().string(containsString("\"value0km\":18000000.00")))
                .andExpect(content().string(containsString("\"suggestedAmount\":10800000.00")))
                .andExpect(content().string(containsString("\"minAmount\":8640000.00")))
                .andExpect(content().string(containsString("\"maxAmount\":12960000.00")));
    }

    @Test
    @DisplayName("CA-SUM-02 — Tector Base 2014 (Ejemplo 2): 12 años, sugerido 44000000.00, rango 35200000.00–52800000.00")
    void caSum02Example2() throws Exception {
        valuation("41", "2014")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleAge").value(12))
                .andExpect(content().string(containsString("\"suggestedAmount\":44000000.00")))
                .andExpect(content().string(containsString("\"minAmount\":35200000.00")))
                .andExpect(content().string(containsString("\"maxAmount\":52800000.00")));
    }

    @Test
    @DisplayName("CA-SUM-04 — Wave 110 Full 2024: 2 años, sugerido 2.588.000, mín. 2.070.000, máx. 3.106.000 (P1)")
    void caSum04RoundingOverRoundedSuggested() throws Exception {
        valuation("14", "2024")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleAge").value(2))
                .andExpect(content().string(containsString("\"value0km\":2875000.00")))
                .andExpect(content().string(containsString("\"suggestedAmount\":2588000.00")))
                .andExpect(content().string(containsString("\"minAmount\":2070000.00")))
                .andExpect(content().string(containsString("\"maxAmount\":3106000.00")));
    }

    @Test
    @DisplayName("CA-SUM-05 — Polo Base 2026 (0 km): 0 años, sugerido 28000000.00, rango 22400000.00–33600000.00")
    void caSum05NewVehicle() throws Exception {
        valuation("7", "2026")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleAge").value(0))
                .andExpect(content().string(containsString("\"suggestedAmount\":28000000.00")))
                .andExpect(content().string(containsString("\"minAmount\":22400000.00")))
                .andExpect(content().string(containsString("\"maxAmount\":33600000.00")));
    }

    @Test
    @DisplayName("CA-SUM-08 — (a) versionId=901 (sin valuación), year=2020: 422 NO_VALUATION con el mensaje del manual")
    void caSum08aNoValuation() throws Exception {
        valuation("901", "2020")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json("""
                        {
                          "code": "NO_VALUATION",
                          "message": "No hay valuación disponible para este vehículo",
                          "fields": []
                        }
                        """, true));
    }

    @Test
    @DisplayName("CA-SUM-09 — Reloj en 01/01/2027, Gol Base 2018: 9 años, sugerido 9900000.00, rango 7920000.00–11880000.00")
    void caSum09AgeByCalendarYear() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2027-01-01T10:00:00-03:00"));
        token = obtainToken();

        valuation("5", "2018")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleAge").value(9))
                .andExpect(content().string(containsString("\"suggestedAmount\":9900000.00")))
                .andExpect(content().string(containsString("\"minAmount\":7920000.00")))
                .andExpect(content().string(containsString("\"maxAmount\":11880000.00")));
    }

    @ParameterizedTest(name = "versionId={0}, year={1}")
    @CsvSource({
            "999, 2020",
            "5, 2027",
            "5, 2009",
            "901, 2009"
    })
    @DisplayName("Versión inexistente, año futuro o anterior a 2010: 422 VEHICLE_NOT_AVAILABLE (antes que NO_VALUATION)")
    void vehicleNotAvailable(String versionId, String year) throws Exception {
        valuation(versionId, year)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json(VEHICLE_NOT_AVAILABLE_JSON, true));
    }

    @ParameterizedTest(name = "versionId={0}, year={1} → {2}")
    @CsvSource(delimiter = ';', value = {
            "; 2018; versionId",
            "5; ; year"
    })
    @DisplayName("Falta un parámetro: 400 VALIDATION_ERROR con el campo en REQUIRED")
    void missingParameter(String versionId, String year, String field) throws Exception {
        var request = get(VALUATIONS);
        if (versionId != null) {
            request.param("versionId", versionId);
        }
        if (year != null) {
            request.param("year", year);
        }
        mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "code": "VALIDATION_ERROR",
                          "message": "Hay datos inválidos",
                          "fields": [ { "field": "%s", "code": "REQUIRED", "message": "Completá este campo" } ]
                        }
                        """.formatted(field), true));
    }

    @Test
    @DisplayName("year=abc: 400 VALIDATION_ERROR con year en INVALID_VALUE")
    void malformedYear() throws Exception {
        valuation("5", "abc")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields[0].field").value("year"))
                .andExpect(jsonPath("$.fields[0].code").value("INVALID_VALUE"));
    }

    @Test
    @DisplayName("versionId=x: 400 VALIDATION_ERROR con versionId en INVALID_VALUE")
    void malformedVersionId() throws Exception {
        valuation("x", "2018")
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "code": "VALIDATION_ERROR",
                          "message": "Hay datos inválidos",
                          "fields": [ { "field": "versionId", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                        }
                        """, true));
    }

    @Test
    @DisplayName("Sin token: 401 UNAUTHENTICATED")
    void withoutToken() throws Exception {
        mockMvc.perform(get(VALUATIONS).param("versionId", "5").param("year", "2018"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    private ResultActions valuation(String versionId, String year) throws Exception {
        return mockMvc.perform(get(VALUATIONS).param("versionId", versionId).param("year", year)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }
}
