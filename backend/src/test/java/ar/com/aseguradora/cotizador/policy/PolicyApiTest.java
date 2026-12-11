package ar.com.aseguradora.cotizador.policy;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Etapa 6: pólizas — emitir y ver (06 §9 y §10, 02-api §7, 03-backend §7.3–7.4). Salvo que el test diga otra cosa,
 * Ana guarda IN-1 a las 10:00 del 20/11/2026 ({@code COT-2026-000001}) y emite a las 11:00. Si un test mueve el reloj
 * más de 8 horas, pide un token nuevo antes de cada petición (06 §1).
 */
class PolicyApiTest extends ApiTestBase {

    private static final String QUOTES = "/api/quotes";
    private static final String POLICIES = "/api/policies";
    private static final String QUOTE_NUMBER = "COT-2026-000001";
    private static final OffsetDateTime EMISSION_TIME = OffsetDateTime.parse("2026-11-20T11:00:00-03:00");

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = obtainToken();
    }

    // ---------------------------------------------------------------- EMI

    @Test
    @DisplayName("CA-EMI-01 — Emitir con startDate 2026-11-20: 201, POL-2026-000001 ACTIVE hasta 2027-11-20; la cotización queda EMITTED")
    void caEmi01Emit() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/policies/POL-2026-000001"))
                .andExpect(jsonPath("$.number").value("POL-2026-000001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value("2026-11-20"))
                .andExpect(jsonPath("$.endDate").value("2027-11-20"))
                .andExpect(jsonPath("$.issuedAt").value("2026-11-20T11:00:00-03:00"))
                .andExpect(jsonPath("$.quoteNumber").value(QUOTE_NUMBER));

        getQuote(QUOTE_NUMBER, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EMITTED"))
                .andExpect(jsonPath("$.policyNumber").value("POL-2026-000001"));

        assertThat(quoteStatusInDatabase()).isEqualTo("EMITTED");
        assertThat(jdbcTemplate.queryForMap(
                "SELECT status, issue_date FROM policies WHERE number = 'POL-2026-000001'"))
                .containsEntry("status", "ACTIVE")
                .containsEntry("issue_date", java.sql.Date.valueOf("2026-11-20"));
        assertThat(policySequenceValue(2026)).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-EMI-01 — La respuesta es exactamente el PolicyDetail de 02-api §7.2, y el GET devuelve lo mismo")
    void caEmi01ExactResponse() throws Exception {
        saveIn1AndMoveToEmissionTime();
        String expected = """
                {
                  "number": "POL-2026-000001",
                  "status": "ACTIVE",
                  "startDate": "2026-11-20",
                  "endDate": "2027-11-20",
                  "issuedAt": "2026-11-20T11:00:00-03:00",
                  "quoteNumber": "COT-2026-000001",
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
                  "insuredAmount": 10800000.00,
                  "monthlyPremium": 46332.00,
                  "taxRate": 0.2100,
                  "taxAmount": 9729.72,
                  "totalAmount": 56061.72
                }
                """.formatted(LUCIA_JSON);
        String amounts = "\"insuredAmount\":10800000.00,\"monthlyPremium\":46332.00,\"taxRate\":0.2100,"
                + "\"taxAmount\":9729.72,\"totalAmount\":56061.72";

        String emitted = emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isCreated())
                .andExpect(content().json(expected, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(emitted).contains(amounts);

        String detail = getPolicy("POL-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(content().json(expected, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(detail).contains(amounts);
        assertThat(objectMapper.readTree(detail)).isEqualTo(objectMapper.readTree(emitted));
    }

    @Test
    @DisplayName("CA-EMI-02 — La póliza conserva las condiciones de la cotización: 10800000.00, THIRD_PARTY_FULL, 46332.00, 9729.72, 56061.72, ABC123, cliente 1")
    void caEmi02SameConditionsAsQuote() throws Exception {
        saveIn1AndMoveToEmissionTime();

        String policyBody = emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plan.code").value("THIRD_PARTY_FULL"))
                .andExpect(jsonPath("$.vehicle.plate").value("ABC123"))
                .andExpect(jsonPath("$.customer.id").value(1))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "\"insuredAmount\":10800000.00,\"monthlyPremium\":46332.00,\"taxRate\":0.2100,"
                                + "\"taxAmount\":9729.72,\"totalAmount\":56061.72")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String quoteBody = getQuote(QUOTE_NUMBER, token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode policy = objectMapper.readTree(policyBody);
        JsonNode quote = objectMapper.readTree(quoteBody);
        for (String field : List.of("customer", "vehicle", "plan", "insuredAmount", "monthlyPremium", "taxRate",
                "taxAmount", "totalAmount")) {
            assertThat(policy.get(field)).as(field).isEqualTo(quote.get(field));
        }
    }

    @Test
    @DisplayName("CA-EMI-03 — startDate 2026-12-20 (hoy + 30 días): 201, endDate 2027-12-20, ACTIVE")
    void caEmi03StartDateAtUpperBound() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emit(QUOTE_NUMBER, "2026-12-20", token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startDate").value("2026-12-20"))
                .andExpect(jsonPath("$.endDate").value("2027-12-20"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("CA-EMI-04 — (a) startDate 2026-11-19 (ayer): 422 INVALID_START_DATE; la cotización sigue CALCULATED y no hay póliza")
    void caEmi04aYesterday() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emit(QUOTE_NUMBER, "2026-11-19", token)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json(INVALID_START_DATE_JSON, true));

        expectNothingEmitted();
    }

    @Test
    @DisplayName("CA-EMI-04 — (b) startDate 2026-12-21 (hoy + 31): 422 INVALID_START_DATE; la cotización sigue CALCULATED y no hay póliza")
    void caEmi04bTooFar() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emit(QUOTE_NUMBER, "2026-12-21", token)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json(INVALID_START_DATE_JSON, true));

        expectNothingEmitted();
    }

    @Test
    @DisplayName("CA-EMI-04 — (c) Sin startDate: 400 VALIDATION_ERROR con fields [startDate REQUIRED]; la cotización sigue CALCULATED y no hay póliza")
    void caEmi04cMissingStartDate() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emitWithBody(QUOTE_NUMBER, "{}", token)
                .andExpect(status().isBadRequest())
                .andExpect(content().json(START_DATE_REQUIRED_JSON, true));

        expectNothingEmitted();
    }

    @Test
    @DisplayName("CA-EMI-05 — Emitir dos veces: la segunda da 409 QUOTE_ALREADY_EMITTED (póliza POL-2026-000001) y hay 1 fila en policies")
    void caEmi05EmitTwice() throws Exception {
        saveIn1AndMoveToEmissionTime();
        emit(QUOTE_NUMBER, "2026-11-20", token).andExpect(status().isCreated());

        emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isConflict())
                .andExpect(content().json(ALREADY_EMITTED_JSON, true));

        assertThat(countPolicies()).isEqualTo(1);
        assertThat(policySequenceValue(2026)).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-EMI-06 — Dos POST …/policy simultáneos: un 201 y un 409 QUOTE_ALREADY_EMITTED; 1 fila en policies y (POL, 2026) = 1")
    void caEmi06ConcurrentEmission() throws Exception {
        saveIn1AndMoveToEmissionTime();
        int requests = 2;
        String body = startDateBody("2026-11-20");
        CountDownLatch ready = new CountDownLatch(requests);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(requests);
        List<MvcResult> results = new ArrayList<>();
        try {
            List<Future<MvcResult>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return mockMvc.perform(post(policyPath(QUOTE_NUMBER)).contentType(MediaType.APPLICATION_JSON)
                            .content(body)
                            .header(HttpHeaders.AUTHORIZATION, bearer(token))).andReturn();
                }));
            }
            assertThat(ready.await(30, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<MvcResult> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(results).extracting(result -> result.getResponse().getStatus())
                .containsExactlyInAnyOrder(201, 409);
        MvcResult conflict = results.stream()
                .filter(result -> result.getResponse().getStatus() == 409)
                .findFirst().orElseThrow();
        assertThat(objectMapper.readTree(conflict.getResponse().getContentAsString(StandardCharsets.UTF_8)))
                .isEqualTo(objectMapper.readTree(ALREADY_EMITTED_JSON));
        assertThat(countPolicies()).isEqualTo(1);
        assertThat(policySequenceValue(2026)).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-EMI-07 — Guardada el 04/11/2026 (vence el 19/11), emitir el 20/11: 422 QUOTE_EXPIRED; queda EXPIRED, sin pólizas ni fila (POL, 2026)")
    void caEmi07ExpiredQuote() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-04T10:00:00-03:00"));
        saveIn1(obtainToken()).andExpect(jsonPath("$.expiresAt").value("2026-11-19"));

        clock.reset();
        emit(QUOTE_NUMBER, "2026-11-20", obtainToken())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json("""
                        { "code": "QUOTE_EXPIRED", "message": "La cotización está vencida. Generá una nueva", "fields": [] }
                        """, true));

        assertThat(quoteStatusInDatabase()).isEqualTo("EXPIRED");
        assertThat(countPolicies()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM number_sequences WHERE sequence_type = 'POL' AND year = 2026", Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("CA-EMI-08 — Guardada el 05/11/2026 (vence el 20/11), emitir el 20/11: 201 (último día de vigencia)")
    void caEmi08LastValidDay() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-05T10:00:00-03:00"));
        saveIn1(obtainToken()).andExpect(jsonPath("$.expiresAt").value("2026-11-20"));

        clock.reset();
        emit(QUOTE_NUMBER, "2026-11-20", obtainToken())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("POL-2026-000001"));
        assertThat(quoteStatusInDatabase()).isEqualTo("EMITTED");
    }

    @Test
    @DisplayName("CA-EMI-09 — (a) Diego emite la cotización de Ana: 404 QUOTE_NOT_FOUND; (b) Diego ve POL-2026-000001 y (c) Ana ve POL-2026-999999: 404 POLICY_NOT_FOUND")
    void caEmi09Visibility() throws Exception {
        saveIn1AndMoveToEmissionTime();
        emit(QUOTE_NUMBER, "2026-11-20", token).andExpect(status().isCreated());
        String diegoToken = obtainToken(DIEGO_EMAIL);

        // (a)
        emit(QUOTE_NUMBER, "2026-11-20", diegoToken)
                .andExpect(status().isNotFound())
                .andExpect(content().json("""
                        { "code": "QUOTE_NOT_FOUND", "message": "Cotización no encontrada", "fields": [] }
                        """, true));
        // (b)
        String otherProducer = getPolicy("POL-2026-000001", diegoToken)
                .andExpect(status().isNotFound())
                .andExpect(content().json(POLICY_NOT_FOUND_JSON, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        // (c)
        String nonExistent = getPolicy("POL-2026-999999", token)
                .andExpect(status().isNotFound())
                .andExpect(content().json(POLICY_NOT_FOUND_JSON, true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(objectMapper.readTree(otherProducer)).isEqualTo(objectMapper.readTree(nonExistent));
        assertThat(countPolicies()).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-EMI-10 — (POL, 2026) en 12; guardada el 28/12/2026 y emitida el 01/01/2027 09:00: POL-2027-000001, endDate 2028-01-01")
    void caEmi10YearOfEmission() throws Exception {
        jdbcTemplate.update("INSERT INTO number_sequences (sequence_type, year, last_value) VALUES ('POL', 2026, 12)");

        clock.setInstant(OffsetDateTime.parse("2026-12-28T10:00:00-03:00"));
        saveIn1(obtainToken())
                .andExpect(jsonPath("$.number").value(QUOTE_NUMBER))
                .andExpect(jsonPath("$.expiresAt").value("2027-01-12"));

        clock.setInstant(OffsetDateTime.parse("2027-01-01T09:00:00-03:00"));
        emit(QUOTE_NUMBER, "2027-01-01", obtainToken())
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/policies/POL-2027-000001"))
                .andExpect(jsonPath("$.number").value("POL-2027-000001"))
                .andExpect(jsonPath("$.endDate").value("2028-01-01"));

        assertThat(policySequenceValue(2026)).isEqualTo(12);
        assertThat(policySequenceValue(2027)).isEqualTo(1);
    }

    // ---------------------------------------------------------------- POL

    @Test
    @DisplayName("CA-POL-01 — Póliza del 20/11/2026 al 20/11/2027: (a) el 20/11/2027 sigue ACTIVE; (b) el 21/11/2027 da EXPIRED y queda guardado")
    void caPol01PolicyExpires() throws Exception {
        saveIn1AndMoveToEmissionTime();
        emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endDate").value("2027-11-20"));

        // (a)
        clock.setInstant(OffsetDateTime.parse("2027-11-20T10:00:00-03:00"));
        getPolicy("POL-2026-000001", obtainToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        assertThat(policyStatusInDatabase()).isEqualTo("ACTIVE");

        // (b)
        clock.setInstant(OffsetDateTime.parse("2027-11-21T10:00:00-03:00"));
        getPolicy("POL-2026-000001", obtainToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPIRED"));
        assertThat(policyStatusInDatabase()).isEqualTo("EXPIRED");
        // Una cotización emitida nunca vence (8.1).
        assertThat(quoteStatusInDatabase()).isEqualTo("EMITTED");
    }

    @Test
    @DisplayName("CA-POL-02 — Emitida con startDate futura 2026-12-20: el GET del 20/11/2026 da ACTIVE")
    void caPol02FutureStartIsActive() throws Exception {
        saveIn1AndMoveToEmissionTime();
        emit(QUOTE_NUMBER, "2026-12-20", token).andExpect(status().isCreated());

        getPolicy("POL-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value("2026-12-20"));
    }

    // ---------------------------------------------------------------- comportamiento sin criterio propio

    @Test
    @DisplayName("issuedAt sin fracción de segundo (02-api §1): con el reloj en 11:00:00.987654321, POST, GET y la base dan 11:00:00")
    void issuedAtIsTruncatedToSeconds() throws Exception {
        saveIn1(token).andExpect(status().isCreated());
        clock.setInstant(OffsetDateTime.parse("2026-11-20T11:00:00.987654321-03:00"));

        emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.issuedAt").value("2026-11-20T11:00:00-03:00"));
        getPolicy("POL-2026-000001", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issuedAt").value("2026-11-20T11:00:00-03:00"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT issued_at = TIMESTAMPTZ '2026-11-20 11:00:00-03' FROM policies", Boolean.class)).isTrue();
    }

    @Test
    @DisplayName("PUT, PATCH y DELETE sobre /api/policies/{n} y métodos distintos de POST sobre …/policy: 405 METHOD_NOT_ALLOWED (02-api §1)")
    void noModificationMethods() throws Exception {
        saveIn1AndMoveToEmissionTime();
        emit(QUOTE_NUMBER, "2026-11-20", token).andExpect(status().isCreated());
        String before = getPolicy("POL-2026-000001", token).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String body = startDateBody("2026-12-01");

        List<MockHttpServletRequestBuilder> requests = List.of(
                put(POLICIES + "/POL-2026-000001").contentType(MediaType.APPLICATION_JSON).content(body),
                patch(POLICIES + "/POL-2026-000001").contentType(MediaType.APPLICATION_JSON).content(body),
                delete(POLICIES + "/POL-2026-000001"),
                get(policyPath(QUOTE_NUMBER)),
                put(policyPath(QUOTE_NUMBER)).contentType(MediaType.APPLICATION_JSON).content(body),
                patch(policyPath(QUOTE_NUMBER)).contentType(MediaType.APPLICATION_JSON).content(body),
                delete(policyPath(QUOTE_NUMBER)));
        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(content().json("""
                            { "code": "METHOD_NOT_ALLOWED", "message": "Operación no permitida", "fields": [] }
                            """, true));
        }

        String after = getPolicy("POL-2026-000001", token).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(objectMapper.readTree(after)).isEqualTo(objectMapper.readTree(before));
        assertThat(countPolicies()).isEqualTo(1);
    }

    @Test
    @DisplayName("Sin startDate se valida antes de buscar la cotización (02-api §7.1 #1): sobre COT-2026-999999 da 400 y no 404")
    void missingStartDateIsCheckedBeforeQuoteLookup() throws Exception {
        emitWithBody("COT-2026-999999", "{}", token)
                .andExpect(status().isBadRequest())
                .andExpect(content().json(START_DATE_REQUIRED_JSON, true));
    }

    @Test
    @DisplayName("startDate null, vacío o sin cuerpo: 400 VALIDATION_ERROR con startDate REQUIRED")
    void nullEmptyOrNoBodyIsRequired() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emitWithBody(QUOTE_NUMBER, "{ \"startDate\": null }", token)
                .andExpect(status().isBadRequest())
                .andExpect(content().json(START_DATE_REQUIRED_JSON, true));
        emitWithBody(QUOTE_NUMBER, "{ \"startDate\": \"\" }", token)
                .andExpect(status().isBadRequest())
                .andExpect(content().json(START_DATE_REQUIRED_JSON, true));
        mockMvc.perform(post(policyPath(QUOTE_NUMBER)).contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(content().json(START_DATE_REQUIRED_JSON, true));

        expectNothingEmitted();
    }

    @Test
    @DisplayName("startDate con formato inválido (\"abc\"): 400 VALIDATION_ERROR con startDate INVALID_VALUE (03-backend §8)")
    void malformedStartDateIsInvalidValue() throws Exception {
        saveIn1AndMoveToEmissionTime();

        emitWithBody(QUOTE_NUMBER, "{ \"startDate\": \"abc\" }", token)
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        { "code": "VALIDATION_ERROR", "message": "Hay datos inválidos",
                          "fields": [ { "field": "startDate", "code": "INVALID_VALUE", "message": "Valor no válido" } ] }
                        """, true));

        expectNothingEmitted();
    }

    @Test
    @DisplayName("Emitir una cotización que ya está EXPIRED en la base: 422 QUOTE_EXPIRED y sigue EXPIRED")
    void alreadyExpiredQuote() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-04T10:00:00-03:00"));
        saveIn1(obtainToken()).andExpect(status().isCreated());
        clock.reset();
        token = obtainToken();
        getQuote(QUOTE_NUMBER, token).andExpect(jsonPath("$.status").value("EXPIRED"));

        emit(QUOTE_NUMBER, "2026-11-20", token)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QUOTE_EXPIRED"));
        assertThat(quoteStatusInDatabase()).isEqualTo("EXPIRED");
        assertThat(countPolicies()).isZero();
    }

    @Test
    @DisplayName("Una cotización vencida tiene prioridad sobre la fecha de inicio inválida (02-api §7.1, orden 4 antes que 5)")
    void expiredBeforeInvalidStartDate() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-04T10:00:00-03:00"));
        saveIn1(obtainToken()).andExpect(status().isCreated());
        clock.reset();

        emit(QUOTE_NUMBER, "2026-11-19", obtainToken())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("QUOTE_EXPIRED"));
        assertThat(quoteStatusInDatabase()).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("Otro productor que pide una póliza vencida ajena recibe 404 y no la pasa a EXPIRED")
    void otherProducerDoesNotExpirePolicy() throws Exception {
        saveIn1AndMoveToEmissionTime();
        emit(QUOTE_NUMBER, "2026-11-20", token).andExpect(status().isCreated());

        clock.setInstant(OffsetDateTime.parse("2027-11-21T10:00:00-03:00"));
        getPolicy("POL-2026-000001", obtainToken(DIEGO_EMAIL)).andExpect(status().isNotFound());

        assertThat(policyStatusInDatabase()).isEqualTo("ACTIVE");
    }

    // ---------------------------------------------------------------- helpers

    private static final String INVALID_START_DATE_JSON = """
            { "code": "INVALID_START_DATE",
              "message": "La fecha de inicio debe estar entre hoy y los próximos 30 días",
              "fields": [] }
            """;

    private static final String START_DATE_REQUIRED_JSON = """
            { "code": "VALIDATION_ERROR", "message": "Hay datos inválidos",
              "fields": [ { "field": "startDate", "code": "REQUIRED", "message": "Completá este campo" } ] }
            """;

    private static final String ALREADY_EMITTED_JSON = """
            { "code": "QUOTE_ALREADY_EMITTED",
              "message": "Esta cotización ya fue emitida (póliza POL-2026-000001)",
              "fields": [] }
            """;

    private static final String POLICY_NOT_FOUND_JSON = """
            { "code": "POLICY_NOT_FOUND", "message": "Póliza no encontrada", "fields": [] }
            """;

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

    /** Precondición de 06 §9: Ana guarda IN-1 a las 10:00 (COT-2026-000001) y el reloj pasa a las 11:00. */
    private void saveIn1AndMoveToEmissionTime() throws Exception {
        saveIn1(token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(QUOTE_NUMBER));
        clock.setInstant(EMISSION_TIME);
    }

    /** IN-1 (06 §1): Ejemplo 1 del manual. */
    private ResultActions saveIn1(String bearerToken) throws Exception {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("documentType", "DNI");
        input.put("documentNumber", "30123456");
        input.put("vehicleType", "AUTO");
        input.put("year", 2018);
        input.put("versionId", 5);
        input.put("usageType", "PRIVATE");
        input.put("plate", "ABC123");
        input.put("planCode", "THIRD_PARTY_FULL");
        input.put("insuredAmount", new BigDecimal("10800000"));
        return mockMvc.perform(post(QUOTES).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input))
                .header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    private static String policyPath(String quoteNumber) {
        return QUOTES + "/" + quoteNumber + "/policy";
    }

    private String startDateBody(String startDate) throws Exception {
        return objectMapper.writeValueAsString(Map.of("startDate", startDate));
    }

    private ResultActions emit(String quoteNumber, String startDate, String bearerToken) throws Exception {
        return emitWithBody(quoteNumber, startDateBody(startDate), bearerToken);
    }

    private ResultActions emitWithBody(String quoteNumber, String body, String bearerToken) throws Exception {
        return mockMvc.perform(post(policyPath(quoteNumber)).contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    private ResultActions getPolicy(String number, String bearerToken) throws Exception {
        return mockMvc.perform(get(POLICIES + "/" + number).header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    private ResultActions getQuote(String number, String bearerToken) throws Exception {
        return mockMvc.perform(get(QUOTES + "/" + number).header(HttpHeaders.AUTHORIZATION, bearer(bearerToken)));
    }

    /** La cotización sigue CALCULATED, sin pólizas y sin consumir números de póliza (CA-EMI-04). */
    private void expectNothingEmitted() {
        assertThat(quoteStatusInDatabase()).isEqualTo("CALCULATED");
        assertThat(countPolicies()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM number_sequences WHERE sequence_type = 'POL'", Integer.class)).isZero();
    }

    private Integer countPolicies() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM policies", Integer.class);
    }

    private Integer policySequenceValue(int year) {
        return jdbcTemplate.queryForObject(
                "SELECT last_value FROM number_sequences WHERE sequence_type = 'POL' AND year = ?", Integer.class,
                year);
    }

    private String quoteStatusInDatabase() {
        return jdbcTemplate.queryForObject("SELECT status FROM quotes WHERE number = ?", String.class, QUOTE_NUMBER);
    }

    private String policyStatusInDatabase() {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM policies WHERE number = 'POL-2026-000001'", String.class);
    }
}
