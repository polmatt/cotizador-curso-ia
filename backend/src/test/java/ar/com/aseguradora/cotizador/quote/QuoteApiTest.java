package ar.com.aseguradora.cotizador.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Etapas 5 y 6: cotizaciones — guardar, listar, ver, vencer y su número de póliza (06 §8, 02-api §6.4–6.7, §7.1,
 * 03-backend §7.1–7.3). Autenticado
 * como Ana Torres; hoy = 20/11/2026 10:00. Si un test mueve el reloj más de 8 horas, pide un token nuevo (06 §1).
 */
class QuoteApiTest extends ApiTestBase {

    private static final String QUOTES = "/api/quotes";
    private static final String CALCULATE = "/api/quotes/calculate";

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = obtainToken();
    }

    /** Restaura la tarifa que cambia CA-COT-03 (03-backend §9). */
    @AfterEach
    void restoreTariffs() {
        jdbcTemplate.update("UPDATE zones SET factor = 1.2000 WHERE code = 'ZONA_1'");
    }

    // ---------------------------------------------------------------- COT

    @Test
    @DisplayName("CA-COT-01 — Guardar IN-1 a las 10:00 del 20/11/2026: 201, COT-2026-000001, vence el 05/12, producer_id 1")
    void caCot01SaveQuote() throws Exception {
        save(in1(), token)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/quotes/COT-2026-000001"))
                .andExpect(jsonPath("$.number").value("COT-2026-000001"))
                .andExpect(jsonPath("$.status").value("CALCULATED"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-20T10:00:00-03:00"))
                .andExpect(jsonPath("$.quoteDate").value("2026-11-20"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-05"))
                .andExpect(jsonPath("$.policyNumber").value(nullValue()))
                .andExpect(content().string(containsString("\"totalAmount\":56061.72")));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT producer_id FROM quotes WHERE number = 'COT-2026-000001'", Long.class)).isEqualTo(1L);
    }

    @Test
    @DisplayName("CA-COT-01 — La respuesta es exactamente el QuoteDetail de 02-api §6.5 (JSON plano, con sus decimales)")
    void caCot01ExactResponse() throws Exception {
        String expected = """
                {
                  "number": "COT-2026-000001",
                  "status": "CALCULATED",
                  "createdAt": "2026-11-20T10:00:00-03:00",
                  "quoteDate": "2026-11-20",
                  "expiresAt": "2026-12-05",
                  "policyNumber": null,
                  "customer": %s,
                  "vehicle": {
                    "vehicleType": "AUTO",
                    "year": 2018,
                    "vehicleAge": 8,
                    "brand": { "id": 2, "name": "Volkswagen" },
                    "model": { "id": 3, "name": "Gol" },
                    "version": { "id": 5, "name": "Base" },
                    "usageType": { "code": "PRIVATE", "name": "Particular" },
                    "plate": "ABC123"
                  },
                  "plan": { "code": "THIRD_PARTY_FULL", "name": "Terceros completo", "description": "RC + robo e incendio totales y parciales + destrucción total + granizo + cristales" },
                  "valuation": {
                    "value0km": 18000000.00,
                    "suggestedAmount": 10800000.00,
                    "minAmount": 8640000.00,
                    "maxAmount": 12960000.00
                  },
                  "insuredAmount": 10800000.00,
                  "factors": {
                    "planRate": 0.0025,
                    "zoneCode": "ZONA_1",
                    "zoneFactor": 1.2000,
                    "usageFactor": 1.0000,
                    "vehicleAgeFactor": 1.1000,
                    "driverAge": 22,
                    "driverAgeFactor": 1.3000
                  },
                  "breakdown": [
                    { "step": "PLAN_BASE",   "operand": 0.0025, "amount": 27000.00 },
                    { "step": "ZONE",        "operand": 1.2000, "amount": 32400.00 },
                    { "step": "USAGE",       "operand": 1.0000, "amount": 32400.00 },
                    { "step": "VEHICLE_AGE", "operand": 1.1000, "amount": 35640.00 },
                    { "step": "DRIVER_AGE",  "operand": 1.3000, "amount": 46332.00 }
                  ],
                  "monthlyPremium": 46332.00,
                  "taxRate": 0.2100,
                  "taxAmount": 9729.72,
                  "totalAmount": 56061.72
                }
                """.formatted(LUCIA_JSON);

        String saved = save(in1(), token)
                .andExpect(status().isCreated())
                .andExpect(content().json(expected, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        expectExactDecimals(saved);

        // El detalle devuelve lo mismo que el guardado.
        String detail = getDetail("COT-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(content().json(expected, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        expectExactDecimals(detail);
        assertThat(objectMapper.readTree(detail)).isEqualTo(objectMapper.readTree(saved));
    }

    @Test
    @DisplayName("CA-COT-02 — (a) IN-1 con insuredAmount 13000000: 422 INSURED_AMOUNT_OUT_OF_RANGE, sin filas en quotes ni en number_sequences")
    void caCot02aOutOfRangeSavesNothing() throws Exception {
        Map<String, Object> input = in1();
        input.put("insuredAmount", new BigDecimal("13000000"));

        save(input, token)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json("""
                        { "code": "INSURED_AMOUNT_OUT_OF_RANGE",
                          "message": "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000",
                          "fields": [] }
                        """, true));

        assertThat(countQuotes()).isZero();
        assertThat(countSequences()).isZero();
    }

    @Test
    @DisplayName("CA-COT-02 — (b) IN-1 con monthlyPremium 1 y totalAmount 1: 201, el backend recalcula (46332.00 / 56061.72)")
    void caCot02bIgnoresReceivedPrices() throws Exception {
        Map<String, Object> input = in1();
        input.put("monthlyPremium", 1);
        input.put("totalAmount", 1);

        save(input, token)
                .andExpect(status().isCreated())
                .andExpect(content().string(containsString(
                        "\"monthlyPremium\":46332.00,\"taxRate\":0.2100,\"taxAmount\":9729.72,\"totalAmount\":56061.72")));

        assertThat(jdbcTemplate.queryForMap(
                "SELECT monthly_premium, total_amount FROM quotes WHERE number = 'COT-2026-000001'"))
                .containsEntry("monthly_premium", new BigDecimal("46332.00"))
                .containsEntry("total_amount", new BigDecimal("56061.72"));
    }

    @Test
    @DisplayName("CA-COT-03 — Cambia zones.factor de ZONA_1 a 1.5000: el detalle no cambia (snapshot) y Cotizar usa la tarifa nueva")
    void caCot03Snapshot() throws Exception {
        save(in1(), token).andExpect(status().isCreated());
        jdbcTemplate.update("UPDATE zones SET factor = 1.5000 WHERE code = 'ZONA_1'");

        // (a) Sin cambios: valores del snapshot, desglose reconstruido con los factores guardados.
        getDetail("COT-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"zoneFactor\":1.2000")))
                .andExpect(content().string(containsString("{\"step\":\"ZONE\",\"operand\":1.2000,\"amount\":32400.00}")))
                .andExpect(content().string(containsString(
                        "\"monthlyPremium\":46332.00,\"taxRate\":0.2100,\"taxAmount\":9729.72,\"totalAmount\":56061.72")));

        // (b) Cotizar usa la tarifa nueva.
        mockMvc.perform(post(CALCULATE).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(in1()))
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"zoneFactor\":1.5000")))
                .andExpect(content().string(containsString(
                        "\"monthlyPremium\":57915.00,\"taxRate\":0.2100,\"taxAmount\":12162.15,\"totalAmount\":70077.15")));
    }

    @Test
    @DisplayName("CA-COT-04 — PUT, PATCH y DELETE sobre /api/quotes/COT-2026-000001: 405 METHOD_NOT_ALLOWED y la cotización no cambia")
    void caCot04NoModification() throws Exception {
        save(in1(), token).andExpect(status().isCreated());
        String before = getDetail("COT-2026-000001", token).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String otherInput = objectMapper.writeValueAsString(in2());

        List<MockHttpServletRequestBuilder> requests = List.of(
                put(QUOTES + "/COT-2026-000001").contentType(MediaType.APPLICATION_JSON).content(otherInput),
                patch(QUOTES + "/COT-2026-000001").contentType(MediaType.APPLICATION_JSON).content(otherInput),
                delete(QUOTES + "/COT-2026-000001"));
        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(content().json("""
                            { "code": "METHOD_NOT_ALLOWED", "message": "Operación no permitida", "fields": [] }
                            """, true));
        }

        String after = getDetail("COT-2026-000001", token).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(objectMapper.readTree(after)).isEqualTo(objectMapper.readTree(before));
        assertThat(countQuotes()).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-COT-05 — (a) Diego pide la cotización de Ana y (b) Ana pide COT-2026-999999: 404 QUOTE_NOT_FOUND, misma respuesta")
    void caCot05Visibility() throws Exception {
        save(in1(), token).andExpect(status().isCreated());
        String diegoToken = obtainToken(DIEGO_EMAIL);

        String otherProducer = getDetail("COT-2026-000001", diegoToken)
                .andExpect(status().isNotFound())
                .andExpect(content().json("""
                        { "code": "QUOTE_NOT_FOUND", "message": "Cotización no encontrada", "fields": [] }
                        """, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String nonExistent = getDetail("COT-2026-999999", token)
                .andExpect(status().isNotFound())
                .andExpect(content().json("""
                        { "code": "QUOTE_NOT_FOUND", "message": "Cotización no encontrada", "fields": [] }
                        """, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(objectMapper.readTree(otherProducer)).isEqualTo(objectMapper.readTree(nonExistent));
    }

    @Test
    @DisplayName("CA-COT-06 — Correlativo compartido: Ana 000001, Diego 000002, Ana 000003; Ana ve [000003, 000001] y Diego [000002]")
    void caCot06SharedSequenceAndOwnList() throws Exception {
        String diegoToken = obtainToken(DIEGO_EMAIL);

        save(in1(), token).andExpect(jsonPath("$.number").value("COT-2026-000001"));
        clock.setInstant(OffsetDateTime.parse("2026-11-20T10:30:00-03:00"));
        save(in2(), diegoToken).andExpect(jsonPath("$.number").value("COT-2026-000002"));
        clock.setInstant(OffsetDateTime.parse("2026-11-20T11:00:00-03:00"));
        Map<String, Object> anaSecond = in1();
        anaSecond.put("plate", "XYZ789");
        save(anaSecond, token).andExpect(jsonPath("$.number").value("COT-2026-000003"));

        list(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].number").value(contains("COT-2026-000003", "COT-2026-000001")));
        list(diegoToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].number").value(contains("COT-2026-000002")));
    }

    @Test
    @DisplayName("CA-COT-06 — Elementos del listado con el formato de 02-api §6.6 (persona y empresa)")
    void caCot06ListItemFormat() throws Exception {
        String diegoToken = obtainToken(DIEGO_EMAIL);
        save(in1(), token).andExpect(status().isCreated());
        clock.setInstant(OffsetDateTime.parse("2026-11-20T10:30:00-03:00"));
        save(in2(), diegoToken).andExpect(status().isCreated());

        String ana = list(token)
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {
                            "number": "COT-2026-000001",
                            "createdAt": "2026-11-20T10:00:00-03:00",
                            "status": "CALCULATED",
                            "customerName": "Lucía Fernández",
                            "vehicleType": "AUTO",
                            "brandName": "Volkswagen",
                            "modelName": "Gol",
                            "planName": "Terceros completo",
                            "totalAmount": 56061.72
                          }
                        ]
                        """, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(ana).contains("\"totalAmount\":56061.72");

        String diego = list(diegoToken)
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {
                            "number": "COT-2026-000002",
                            "createdAt": "2026-11-20T10:30:00-03:00",
                            "status": "CALCULATED",
                            "customerName": "Transportes del Litoral S.A.",
                            "vehicleType": "CAMION",
                            "brandName": "Iveco",
                            "modelName": "Tector",
                            "planName": "RC — Responsabilidad civil",
                            "totalAmount": 99825.00
                          }
                        ]
                        """, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(diego).contains("\"totalAmount\":99825.00");
    }

    @Test
    @DisplayName("CA-COT-07 — Secuencia (COT, 2026) en 57: el 31/12/2026 23:59 da COT-2026-000058 y el 01/01/2027 00:01 da COT-2027-000001")
    void caCot07YearChange() throws Exception {
        jdbcTemplate.update("INSERT INTO number_sequences (sequence_type, year, last_value) VALUES ('COT', 2026, 57)");

        // (a) 31/12/2026 23:59 en hora argentina (01/01/2027 02:59 UTC).
        clock.setInstant(OffsetDateTime.parse("2026-12-31T23:59:00-03:00"));
        token = obtainToken();
        save(in1(), token)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/quotes/COT-2026-000058"))
                .andExpect(jsonPath("$.number").value("COT-2026-000058"))
                .andExpect(jsonPath("$.quoteDate").value("2026-12-31"))
                .andExpect(jsonPath("$.expiresAt").value("2027-01-15"));

        // (b) 01/01/2027 00:01.
        clock.setInstant(OffsetDateTime.parse("2027-01-01T00:01:00-03:00"));
        save(in1(), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("COT-2027-000001"));

        assertThat(sequenceValue(2026)).isEqualTo(58);
        assertThat(sequenceValue(2027)).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-COT-08 — 10 POST /api/quotes simultáneos: 10 respuestas 201 con COT-2026-000001 a 000010; (COT, 2026) = 10")
    void caCot08ConcurrentSaves() throws Exception {
        int requests = 10;
        String body = objectMapper.writeValueAsString(in1());
        CountDownLatch ready = new CountDownLatch(requests);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(requests);
        try {
            List<Future<MvcResult>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return mockMvc.perform(post(QUOTES).contentType(MediaType.APPLICATION_JSON)
                            .content(body)
                            .header(HttpHeaders.AUTHORIZATION, bearer(token))).andReturn();
                }));
            }
            assertThat(ready.await(30, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<String> numbers = new ArrayList<>();
            for (Future<MvcResult> future : futures) {
                MvcResult result = future.get(60, TimeUnit.SECONDS);
                assertThat(result.getResponse().getStatus()).isEqualTo(201);
                numbers.add(objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                        .get("number").asText());
            }

            assertThat(numbers).containsExactlyInAnyOrderElementsOf(
                    IntStream.rangeClosed(1, requests).mapToObj(n -> "COT-2026-%06d".formatted(n)).toList());
        } finally {
            executor.shutdownNow();
        }
        assertThat(sequenceValue(2026)).isEqualTo(10);
        assertThat(countQuotes()).isEqualTo(10);
    }

    @Test
    @DisplayName("CA-COT-09 — Guardada el 05/11/2026 (vence el 20/11): el 20/11/2026 el detalle sigue CALCULATED")
    void caCot09ExpiresAtDayIsStillValid() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-05T10:00:00-03:00"));
        save(in1(), obtainToken())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value("2026-11-20"));

        clock.reset();
        getDetail("COT-2026-000001", obtainToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CALCULATED"));
        assertThat(statusInDatabase("COT-2026-000001")).isEqualTo("CALCULATED");
    }

    @Test
    @DisplayName("CA-COT-10 — Guardada el 04/11/2026 (vence el 19/11): el 20/11/2026 el detalle da EXPIRED y queda guardado")
    void caCot10DetailExpires() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-04T10:00:00-03:00"));
        save(in1(), obtainToken())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value("2026-11-19"));

        clock.reset();
        getDetail("COT-2026-000001", obtainToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPIRED"));
        assertThat(statusInDatabase("COT-2026-000001")).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("CA-COT-11 — Mismo escenario que CA-COT-10 consultando el listado: el elemento da EXPIRED y queda guardado")
    void caCot11ListExpires() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-04T10:00:00-03:00"));
        save(in1(), obtainToken()).andExpect(status().isCreated());

        clock.reset();
        list(obtainToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].number").value("COT-2026-000001"))
                .andExpect(jsonPath("$[0].status").value("EXPIRED"));
        assertThat(statusInDatabase("COT-2026-000001")).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("CA-COT-12 — Guardada el 01/11/2026 (vence el 16/11) y emitida el 05/11: el 20/11/2026 detalle y listado dan EMITTED")
    void caCot12EmittedQuoteNeverExpires() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-01T10:00:00-03:00"));
        save(in1(), obtainToken())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value("2026-11-16"));

        clock.setInstant(OffsetDateTime.parse("2026-11-05T10:00:00-03:00"));
        emit("COT-2026-000001", "2026-11-05", obtainToken()).andExpect(status().isCreated());

        clock.reset();
        String freshToken = obtainToken();
        getDetail("COT-2026-000001", freshToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EMITTED"))
                .andExpect(jsonPath("$.policyNumber").value("POL-2026-000001"));
        list(freshToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("EMITTED"));
        assertThat(statusInDatabase("COT-2026-000001")).isEqualTo("EMITTED");
    }

    @Test
    @DisplayName("CA-COT-13 — Detalle antes de emitir: policyNumber null; después de emitir con startDate 2026-11-20: EMITTED y POL-2026-000001")
    void caCot13PolicyNumberInDetail() throws Exception {
        save(in1(), token).andExpect(status().isCreated());
        getDetail("COT-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CALCULATED"))
                .andExpect(jsonPath("$.policyNumber").value(nullValue()));

        emit("COT-2026-000001", "2026-11-20", token).andExpect(status().isCreated());

        getDetail("COT-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EMITTED"))
                .andExpect(jsonPath("$.policyNumber").value("POL-2026-000001"));
    }

    // ---------------------------------------------------------------- otros criterios de la etapa 5

    @Test
    @DisplayName("CA-CALC-11 — Cotizar no guarda ni consume números: listado [] y number_sequences vacío; después Guardar da COT-2026-000001")
    void caCalc11CalculateDoesNotSave() throws Exception {
        mockMvc.perform(post(CALCULATE).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(in1()))
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());

        list(token)
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
        assertThat(countSequences()).isZero();

        save(in1(), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("COT-2026-000001"));
    }

    @Test
    @DisplayName("CA-CLI-10 — (c) Guardar IN-1 con Tomás Medina (DNI 45123456, 17 años): 422 CUSTOMER_UNDERAGE y ninguna fila en quotes")
    void caCli10cUnderageIsNotSaved() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "45123456");

        save(input, token)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json("""
                        { "code": "CUSTOMER_UNDERAGE", "message": "El cliente debe ser mayor de 18 años", "fields": [] }
                        """, true));

        assertThat(countQuotes()).isZero();
        assertThat(countSequences()).isZero();
    }

    @Test
    @DisplayName("CA-VEH-12 — (b) Guardar IN-1 con plate \"abc123\": 201 y en la base quotes.plate = 'ABC123'")
    void caVeh12bPlateSavedInUpperCase() throws Exception {
        Map<String, Object> input = in1();
        input.put("plate", "abc123");

        save(input, token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicle.plate").value("ABC123"));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT plate FROM quotes WHERE number = 'COT-2026-000001'", String.class)).isEqualTo("ABC123");
    }

    // ---------------------------------------------------------------- comportamiento sin criterio propio

    @Test
    @DisplayName("customer.age del detalle se calcula a hoy; factors.driverAge es la edad del snapshot")
    void detailCustomerAgeIsAtToday() throws Exception {
        // Lucía nació el 15/03/2004: el 14/03/2027 tiene 22 y el 15/03/2027 cumple 23.
        clock.setInstant(OffsetDateTime.parse("2027-03-14T10:00:00-03:00"));
        save(in1(), obtainToken())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.age").value(22))
                .andExpect(jsonPath("$.factors.driverAge").value(22));

        clock.setInstant(OffsetDateTime.parse("2027-03-15T10:00:00-03:00"));
        getDetail("COT-2027-000001", obtainToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.age").value(23))
                .andExpect(jsonPath("$.factors.driverAge").value(22));
    }

    @Test
    @DisplayName("Otro productor que pide una cotización vencida ajena recibe 404 y no la pasa a EXPIRED")
    void otherProducerDoesNotExpireQuote() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-04T10:00:00-03:00"));
        save(in1(), obtainToken()).andExpect(status().isCreated());

        clock.reset();
        String diegoToken = obtainToken(DIEGO_EMAIL);
        getDetail("COT-2026-000001", diegoToken).andExpect(status().isNotFound());
        list(diegoToken).andExpect(content().json("[]", true));

        assertThat(statusInDatabase("COT-2026-000001")).isEqualTo("CALCULATED");
    }

    @Test
    @DisplayName("Guardar con errores de formato: 400 VALIDATION_ERROR y no consume números")
    void saveWithValidationErrorSavesNothing() throws Exception {
        Map<String, Object> input = in1();
        input.put("plate", "AB123CD");

        save(input, token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields[0].field").value("plate"))
                .andExpect(jsonPath("$.fields[0].code").value("INVALID_PLATE"));

        assertThat(countQuotes()).isZero();
        assertThat(countSequences()).isZero();
    }

    @Test
    @DisplayName("Guardar IN-2 (empresa): driverAge null en el snapshot y en la respuesta")
    void saveCompanyQuote() throws Exception {
        save(in2(), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.age").value(nullValue()))
                .andExpect(jsonPath("$.factors.driverAge").value(nullValue()))
                .andExpect(content().string(containsString("\"driverAgeFactor\":1.0000")))
                .andExpect(content().string(containsString("\"totalAmount\":99825.00")));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT driver_age FROM quotes WHERE number = 'COT-2026-000001'", Integer.class)).isNull();
    }

    @Test
    @DisplayName("Listado con el mismo createdAt: primero la guardada última, id desc (02-api §6.6)")
    void listSameCreatedAtOrderedByIdDesc() throws Exception {
        save(in1(), token).andExpect(status().isCreated());
        save(in1(), token).andExpect(status().isCreated());

        list(token).andExpect(jsonPath("$[*].number").value(contains("COT-2026-000002", "COT-2026-000001")));
    }

    @Test
    @DisplayName("createdAt sin fracción de segundo (02-api §1): con el reloj en 10:00:00.123456789, POST, GET y listado dan 2026-11-20T10:00:00-03:00")
    void createdAtIsTruncatedToSeconds() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-20T10:00:00.123456789-03:00"));

        save(in1(), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt").value("2026-11-20T10:00:00-03:00"));
        getDetail("COT-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdAt").value("2026-11-20T10:00:00-03:00"));
        list(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].createdAt").value("2026-11-20T10:00:00-03:00"));
    }

    @Test
    @DisplayName("GET /api/quotes/calculate: se toma como número de cotización inexistente, 404 QUOTE_NOT_FOUND (02-api §6.7)")
    void getCalculateIsQuoteNotFound() throws Exception {
        getDetail("calculate", token)
                .andExpect(status().isNotFound())
                .andExpect(content().json("""
                        { "code": "QUOTE_NOT_FOUND", "message": "Cotización no encontrada", "fields": [] }
                        """, true));
    }

    @Test
    @DisplayName("GET /api/quotes sin cotizaciones: 200 []")
    void emptyList() throws Exception {
        list(token).andExpect(status().isOk()).andExpect(content().json("[]", true));
    }

    // ---------------------------------------------------------------- helpers

    private static final String LUCIA_JSON = """
            {
              "id": 1,
              "documentType": "DNI",
              "documentNumber": "30123456",
              "customerType": "PERSON",
              "firstName": "Lucía",
              "lastName": "Fernández",
              "businessName": null,
              "birthDate": "2004-03-15",
              "age": 22,
              "email": "lucia.fernandez@correo.test",
              "phone": "11 4555-0101",
              "address": "Av. Corrientes 1234, piso 3 A",
              "postalCode": "C1043",
              "location": { "id": 1, "name": "CABA", "province": "CABA", "zoneCode": "ZONA_1" }
            }
            """;

    /** IN-1 (06 §1): Ejemplo 1 del manual. */
    private static Map<String, Object> in1() {
        return input("DNI", "30123456", "AUTO", 2018, 5, "PRIVATE", "ABC123", "THIRD_PARTY_FULL", "10800000");
    }

    /** IN-2 (06 §1): Ejemplo 2 del manual. */
    private static Map<String, Object> in2() {
        return input("CUIT", "30-71234567-1", "CAMION", 2014, 41, "CARGO", "TRK456", "RC", "50000000");
    }

    private static Map<String, Object> input(String documentType, String documentNumber, String vehicleType,
            int year, long versionId, String usageType, String plate, String planCode, String insuredAmount) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("documentType", documentType);
        input.put("documentNumber", documentNumber);
        input.put("vehicleType", vehicleType);
        input.put("year", year);
        input.put("versionId", versionId);
        input.put("usageType", usageType);
        input.put("plate", plate);
        input.put("planCode", planCode);
        input.put("insuredAmount", new BigDecimal(insuredAmount));
        return input;
    }

    private ResultActions save(Map<String, Object> body, String bearerToken) throws Exception {
        return mockMvc.perform(post(QUOTES).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
                .header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    /** Emitir póliza (02-api §7.1). */
    private ResultActions emit(String number, String startDate, String bearerToken) throws Exception {
        return mockMvc.perform(post(QUOTES + "/" + number + "/policy").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("startDate", startDate)))
                .header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    private ResultActions getDetail(String number, String bearerToken) throws Exception {
        return mockMvc.perform(get(QUOTES + "/" + number).header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    private ResultActions list(String bearerToken) throws Exception {
        return mockMvc.perform(get(QUOTES).header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    /** Importes con 2 decimales y tasas con 4, tal como en el texto de la respuesta (02-api §1). */
    private void expectExactDecimals(String body) throws Exception {
        assertThat(body)
                .contains("\"value0km\":18000000.00,\"suggestedAmount\":10800000.00,\"minAmount\":8640000.00,\"maxAmount\":12960000.00")
                .contains("\"insuredAmount\":10800000.00")
                .contains("\"planRate\":0.0025,\"zoneCode\":\"ZONA_1\",\"zoneFactor\":1.2000,\"usageFactor\":1.0000,\"vehicleAgeFactor\":1.1000,\"driverAge\":22,\"driverAgeFactor\":1.3000")
                .contains("{\"step\":\"PLAN_BASE\",\"operand\":0.0025,\"amount\":27000.00}")
                .contains("{\"step\":\"DRIVER_AGE\",\"operand\":1.3000,\"amount\":46332.00}")
                .contains("\"monthlyPremium\":46332.00,\"taxRate\":0.2100,\"taxAmount\":9729.72,\"totalAmount\":56061.72");
        JsonNode tree = objectMapper.readTree(body);
        assertThat(tree.has("calculation")).isFalse();
    }

    private Integer countQuotes() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM quotes", Integer.class);
    }

    private Integer countSequences() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM number_sequences", Integer.class);
    }

    private Integer sequenceValue(int year) {
        return jdbcTemplate.queryForObject(
                "SELECT last_value FROM number_sequences WHERE sequence_type = 'COT' AND year = ?", Integer.class, year);
    }

    private String statusInDatabase(String number) {
        return jdbcTemplate.queryForObject("SELECT status FROM quotes WHERE number = ?", String.class, number);
    }
}
