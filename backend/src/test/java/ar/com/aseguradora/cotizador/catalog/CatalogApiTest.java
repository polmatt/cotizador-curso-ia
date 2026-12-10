package ar.com.aseguradora.cotizador.catalog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import java.time.OffsetDateTime;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Etapa 3: catálogos (06 §4 y §6, 02-api §5). Autenticado como Ana Torres. */
class CatalogApiTest extends ApiTestBase {

    private static final String VEHICLE_TYPES = "/api/catalog/vehicle-types";
    private static final String YEARS = "/api/catalog/years";
    private static final String BRANDS = "/api/catalog/brands";
    private static final String MODELS = "/api/catalog/models";
    private static final String VERSIONS = "/api/catalog/versions";
    private static final String USAGE_TYPES = "/api/catalog/usage-types";
    private static final String PLANS = "/api/catalog/plans";

    private static final String PLANS_JSON = """
            [
              { "code": "RC", "name": "RC — Responsabilidad civil", "description": "Daños a terceros",
                "monthlyRate": 0.0010 },
              { "code": "THIRD_PARTY_FULL", "name": "Terceros completo",
                "description": "RC + robo e incendio totales y parciales + destrucción total + granizo + cristales",
                "monthlyRate": 0.0025 },
              { "code": "ALL_RISK", "name": "Todo riesgo",
                "description": "Terceros completo + daños parciales al propio vehículo",
                "monthlyRate": 0.0045 }
            ]
            """;

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = obtainToken();
    }

    // --- CA-VEH-01 ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("CA-VEH-01 — Tipos de vehículo: AUTO \"Auto\", MOTO \"Moto\", CAMIONETA \"Camioneta\", CAMION \"Camión\", en ese orden")
    void caVeh01VehicleTypes() throws Exception {
        perform(get(VEHICLE_TYPES))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        [
                          { "code": "AUTO", "name": "Auto" },
                          { "code": "MOTO", "name": "Moto" },
                          { "code": "CAMIONETA", "name": "Camioneta" },
                          { "code": "CAMION", "name": "Camión" }
                        ]
                        """, true));
    }

    // --- CA-VEH-02 ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("CA-VEH-02 — (a) Años: 17 elementos, 2026, 2025, …, 2010")
    void caVeh02aYears() throws Exception {
        Integer[] expected = IntStream.iterate(2026, year -> year >= 2010, year -> year - 1).boxed()
                .toArray(Integer[]::new);
        perform(get(YEARS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(17)))
                .andExpect(jsonPath("$", contains(expected)))
                .andExpect(jsonPath("$[0]").value(2026))
                .andExpect(jsonPath("$[16]").value(2010));
    }

    @Test
    @DisplayName("CA-VEH-02 — (b) Reloj en 01/01/2027: 18 elementos, el primero 2027 y el último 2010")
    void caVeh02bYearsNextYear() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2027-01-01T10:00:00-03:00"));
        token = obtainToken();

        perform(get(YEARS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(18)))
                .andExpect(jsonPath("$[0]").value(2027))
                .andExpect(jsonPath("$[17]").value(2010));
    }

    // --- CA-VEH-04 ---------------------------------------------------------------------------------------------

    @ParameterizedTest(name = "{0} {1} → [{2}]")
    @CsvSource(delimiter = ';', value = {
            "AUTO; 2017; Fiat, Toyota, Volkswagen",
            "CAMIONETA; 2015; Ford, Toyota, Volkswagen",
            "MOTO; 2020; Honda, Motomel, Yamaha",
            "CAMION; 2026; Iveco, Mercedes-Benz, Scania"
    })
    @DisplayName("CA-VEH-04 — Marcas por tipo y año, en orden alfabético")
    void caVeh04Brands(String vehicleType, int year, String expectedNames) throws Exception {
        perform(get(BRANDS).param("vehicleType", vehicleType).param("year", String.valueOf(year)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains(expectedNames.split(", "))));
    }

    @Test
    @DisplayName("CA-VEH-04 — (a) AUTO 2017: la respuesta tiene id y name de cada marca")
    void caVeh04BrandsExactResponse() throws Exception {
        perform(get(BRANDS).param("vehicleType", "AUTO").param("year", "2017"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          { "id": 3, "name": "Fiat" },
                          { "id": 1, "name": "Toyota" },
                          { "id": 2, "name": "Volkswagen" }
                        ]
                        """, true));
    }

    // --- CA-VEH-05 ---------------------------------------------------------------------------------------------

    @ParameterizedTest(name = "AUTO {0}, marca {1} → [{2}]")
    @CsvSource(delimiter = ';', value = {
            "2017; 2; Gol",
            "2018; 2; Gol, Polo",
            "2017; 3; Argo",
            "2018; 3; Argo, Cronos"
    })
    @DisplayName("CA-VEH-05 — Modelos AUTO de Volkswagen (2) y Fiat (3) en 2017 y 2018")
    void caVeh05Models(int year, long brandId, String expectedNames) throws Exception {
        perform(get(MODELS).param("vehicleType", "AUTO").param("year", String.valueOf(year))
                .param("brandId", String.valueOf(brandId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains(expectedNames.split(", "))));
    }

    @Test
    @DisplayName("CA-VEH-05 — (b) AUTO 2018 Volkswagen: [{ id: 3, Gol }, { id: 4, Polo }]")
    void caVeh05ModelsExactResponse() throws Exception {
        perform(get(MODELS).param("vehicleType", "AUTO").param("year", "2018").param("brandId", "2"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [ { "id": 3, "name": "Gol" }, { "id": 4, "name": "Polo" } ]
                        """, true));
    }

    // --- CA-VEH-06 ---------------------------------------------------------------------------------------------

    @ParameterizedTest(name = "CAMIONETA {0}, Ford → [{1}]")
    @CsvSource(delimiter = ';', value = {
            "2021; Ranger",
            "2022; Maverick, Ranger"
    })
    @DisplayName("CA-VEH-06 — Modelos CAMIONETA de Ford (7): 2021 → [Ranger], 2022 → [Maverick, Ranger]")
    void caVeh06FordPickups(int year, String expectedNames) throws Exception {
        perform(get(MODELS).param("vehicleType", "CAMIONETA").param("year", String.valueOf(year))
                .param("brandId", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains(expectedNames.split(", "))));
    }

    // --- CA-VEH-07 ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("CA-VEH-07 — Versiones del Gol (modelId=3): [{ id: 5, Base }, { id: 6, Full }]")
    void caVeh07Versions() throws Exception {
        perform(get(VERSIONS).param("modelId", "3"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [ { "id": 5, "name": "Base" }, { "id": 6, "name": "Full" } ]
                        """, true));
    }

    // --- CA-VEH-10 ---------------------------------------------------------------------------------------------

    @ParameterizedTest(name = "{0} → [{1}]")
    @CsvSource(delimiter = ';', value = {
            "AUTO; PRIVATE, COMMERCIAL, TAXI, DELIVERY",
            "MOTO; PRIVATE, COMMERCIAL, DELIVERY",
            "CAMIONETA; PRIVATE, COMMERCIAL, CARGO, AGRICULTURAL, DELIVERY",
            "CAMION; PRIVATE, COMMERCIAL, CARGO, PASSENGER, AGRICULTURAL"
    })
    @DisplayName("CA-VEH-10 — Usos permitidos por tipo de vehículo, por display_order")
    void caVeh10UsageTypes(String vehicleType, String expectedCodes) throws Exception {
        perform(get(USAGE_TYPES).param("vehicleType", vehicleType))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains(expectedCodes.split(", "))));
    }

    @Test
    @DisplayName("CA-VEH-10 — MOTO: code y name de cada uso")
    void caVeh10UsageTypesExactResponse() throws Exception {
        perform(get(USAGE_TYPES).param("vehicleType", "MOTO"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          { "code": "PRIVATE", "name": "Particular" },
                          { "code": "COMMERCIAL", "name": "Comercial" },
                          { "code": "DELIVERY", "name": "Delivery" }
                        ]
                        """, true));
    }

    // --- CA-PLAN-01 --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("CA-PLAN-01 — 3 planes en orden RC, THIRD_PARTY_FULL, ALL_RISK con nombre, descripción y tasa de 05 §5")
    void caPlan01Plans() throws Exception {
        perform(get(PLANS))
                .andExpect(status().isOk())
                .andExpect(content().json(PLANS_JSON, true))
                .andExpect(jsonPath("$[*].code", contains("RC", "THIRD_PARTY_FULL", "ALL_RISK")))
                .andExpect(content().string(containsString("\"monthlyRate\":0.0010")))
                .andExpect(content().string(containsString("\"monthlyRate\":0.0025")))
                .andExpect(content().string(containsString("\"monthlyRate\":0.0045")));
    }

    @Test
    @DisplayName("CA-PLAN-01 — No se filtra por tipo de vehículo: con ?vehicleType=CAMION devuelve los mismos 3 planes")
    void caPlan01PlansIgnoreVehicleType() throws Exception {
        perform(get(PLANS).param("vehicleType", "CAMION"))
                .andExpect(status().isOk())
                .andExpect(content().json(PLANS_JSON, true))
                .andExpect(content().string(containsString("\"monthlyRate\":0.0010")));
    }

    // --- Validación de parámetros y otros casos -----------------------------------------------------------------

    @ParameterizedTest(name = "{0} sin {1}")
    @CsvSource(delimiter = ';', value = {
            "/api/catalog/brands?year=2017; vehicleType",
            "/api/catalog/brands?vehicleType=AUTO; year",
            "/api/catalog/brands?vehicleType=&year=2017; vehicleType",
            "/api/catalog/brands?vehicleType=AUTO&year=; year",
            "/api/catalog/models?vehicleType=AUTO&year=2017; brandId",
            "/api/catalog/versions; modelId",
            "/api/catalog/usage-types; vehicleType",
            "/api/catalog/usage-types?vehicleType=; vehicleType"
    })
    @DisplayName("Parámetro ausente o vacío: 400 VALIDATION_ERROR con el campo en REQUIRED (único error)")
    void missingParameterIsRequired(String url, String field) throws Exception {
        perform(get(url))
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
    @DisplayName("Modelos sin ningún parámetro: 400 VALIDATION_ERROR con los tres campos en REQUIRED")
    void modelsWithoutParameters() throws Exception {
        perform(get(MODELS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields", hasSize(3)))
                .andExpect(jsonPath("$.fields[*].code", contains("REQUIRED", "REQUIRED", "REQUIRED")));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = ';', value = {
            "/api/catalog/brands?vehicleType=BICI&year=2017",
            "/api/catalog/brands?vehicleType=auto&year=2017",
            "/api/catalog/models?vehicleType=TRACTOR&year=2017&brandId=2",
            "/api/catalog/usage-types?vehicleType=camion"
    })
    @DisplayName("vehicleType inexistente (incluido en minúsculas): 400 VALIDATION_ERROR con vehicleType en INVALID_VALUE")
    void unknownVehicleTypeIsInvalidValue(String url) throws Exception {
        perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "code": "VALIDATION_ERROR",
                          "message": "Hay datos inválidos",
                          "fields": [ { "field": "vehicleType", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                        }
                        """, true));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = ';', value = {
            "/api/catalog/brands?vehicleType=AUTO&year=abc; year",
            "/api/catalog/models?vehicleType=AUTO&year=2017&brandId=x; brandId",
            "/api/catalog/versions?modelId=abc; modelId"
    })
    @DisplayName("Número mal formado (por ejemplo year=abc): 400 VALIDATION_ERROR con el parámetro en INVALID_VALUE")
    void malformedNumberIsInvalidValue(String url, String field) throws Exception {
        perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "code": "VALIDATION_ERROR",
                          "message": "Hay datos inválidos",
                          "fields": [ { "field": "%s", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                        }
                        """.formatted(field), true));
    }

    @ParameterizedTest(name = "year={0}")
    @ValueSource(ints = {2009, 2027})
    @DisplayName("Marcas y modelos con año fuera de rango (2009 o futuro): []")
    void yearOutOfRangeReturnsEmpty(int year) throws Exception {
        perform(get(BRANDS).param("vehicleType", "AUTO").param("year", String.valueOf(year)))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
        perform(get(MODELS).param("vehicleType", "AUTO").param("year", String.valueOf(year)).param("brandId", "2"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
    }

    @Test
    @DisplayName("brandId o modelId inexistente: []")
    void unknownIdsReturnEmpty() throws Exception {
        perform(get(MODELS).param("vehicleType", "AUTO").param("year", "2020").param("brandId", "999"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
        perform(get(VERSIONS).param("modelId", "999"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
    }

    @Test
    @DisplayName("Marca con modelos de otro tipo: Toyota (1) con MOTO 2020 → []")
    void brandWithoutModelsOfType() throws Exception {
        perform(get(MODELS).param("vehicleType", "MOTO").param("year", "2020").param("brandId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {VEHICLE_TYPES, YEARS, PLANS, "/api/catalog/versions?modelId=3"})
    @DisplayName("Sin token: 401 UNAUTHENTICATED")
    void withoutToken(String url) throws Exception {
        mockMvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }
}
