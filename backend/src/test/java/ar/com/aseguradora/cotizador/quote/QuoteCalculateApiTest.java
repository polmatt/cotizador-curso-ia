package ar.com.aseguradora.cotizador.quote;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Etapa 4: {@code POST /api/quotes/calculate} (06 §3–§7, 02-api §6.1–6.3, 03-backend §5). Autenticado como Ana
 * Torres; hoy = 20/11/2026 10:00.
 */
class QuoteCalculateApiTest extends ApiTestBase {

    private static final String CALCULATE = "/api/quotes/calculate";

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

    private static final String TRANSPORTES_JSON = """
            {
              "id": 5,
              "documentType": "CUIT",
              "documentNumber": "30712345671",
              "customerType": "COMPANY",
              "firstName": null,
              "lastName": null,
              "businessName": "Transportes del Litoral S.A.",
              "birthDate": null,
              "age": null,
              "email": "contacto@transporteslitoral.test",
              "phone": "341 455-0105",
              "address": "Av. Pellegrini 2500",
              "postalCode": "S2000",
              "location": { "id": 9, "name": "Rosario", "province": "Santa Fe", "zoneCode": "ZONA_5" }
            }
            """;

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = obtainToken();
    }

    // ---------------------------------------------------------------- CALC

    @Test
    @DisplayName("CA-CALC-01 — Ejemplo 1 del manual (IN-1): prima 46332.00, impuestos 9729.72, total 56061.72")
    void caCalc01Example1() throws Exception {
        ResultActions result = calculate(in1()).andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle.vehicleAge").value(8))
                .andExpect(jsonPath("$.factors.driverAge").value(22));
        expectBreakdown(result,
                "PLAN_BASE", "0.0025", "27000.00",
                "ZONE", "1.2000", "32400.00",
                "USAGE", "1.0000", "32400.00",
                "VEHICLE_AGE", "1.1000", "35640.00",
                "DRIVER_AGE", "1.3000", "46332.00");
        expectTotals(result, "46332.00", "9729.72", "56061.72");
    }

    @Test
    @DisplayName("CA-CALC-01 — La respuesta es exactamente el QuoteCalculation de 02-api §6.2, con sus decimales")
    void caCalc01ExactResponse() throws Exception {
        calculate(in1())
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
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
                        """.formatted(LUCIA_JSON), true))
                .andExpect(content().string(containsString(
                        "\"valuation\":{\"value0km\":18000000.00,\"suggestedAmount\":10800000.00,"
                                + "\"minAmount\":8640000.00,\"maxAmount\":12960000.00}")))
                .andExpect(content().string(containsString("\"insuredAmount\":10800000.00")))
                .andExpect(content().string(containsString(
                        "\"factors\":{\"planRate\":0.0025,\"zoneCode\":\"ZONA_1\",\"zoneFactor\":1.2000,"
                                + "\"usageFactor\":1.0000,\"vehicleAgeFactor\":1.1000,\"driverAge\":22,"
                                + "\"driverAgeFactor\":1.3000}")))
                .andExpect(content().string(containsString(
                        "\"monthlyPremium\":46332.00,\"taxRate\":0.2100,\"taxAmount\":9729.72,"
                                + "\"totalAmount\":56061.72")));
    }

    @Test
    @DisplayName("CA-CALC-02 — Ejemplo 2 del manual (IN-2, empresa, suma ajustada): prima 82500.00, total 99825.00, driverAge null")
    void caCalc02Example2() throws Exception {
        ResultActions result = calculate(in2()).andExpect(status().isOk())
                .andExpect(jsonPath("$.factors.driverAge").value(nullValue()))
                .andExpect(content().string(containsString("\"driverAge\":null,\"driverAgeFactor\":1.0000")));
        expectBreakdown(result,
                "PLAN_BASE", "0.0010", "50000.00",
                "ZONE", "1.1000", "55000.00",
                "USAGE", "1.2500", "68750.00",
                "VEHICLE_AGE", "1.2000", "82500.00",
                "DRIVER_AGE", "1.0000", "82500.00");
        expectTotals(result, "82500.00", "17325.00", "99825.00");
    }

    @Test
    @DisplayName("CA-CALC-02 — La respuesta es exactamente el QuoteCalculation de 02-api §6.2 para una empresa")
    void caCalc02ExactResponse() throws Exception {
        calculate(in2())
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "customer": %s,
                          "vehicle": {
                            "vehicleType": "CAMION",
                            "year": 2014,
                            "vehicleAge": 12,
                            "brand": { "id": 9, "name": "Iveco" },
                            "model": { "id": 21, "name": "Tector" },
                            "version": { "id": 41, "name": "Base" },
                            "usageType": { "code": "CARGO", "name": "Transporte de carga" },
                            "plate": "TRK456"
                          },
                          "plan": { "code": "RC", "name": "RC — Responsabilidad civil", "description": "Daños a terceros" },
                          "valuation": {
                            "value0km": 110000000.00,
                            "suggestedAmount": 44000000.00,
                            "minAmount": 35200000.00,
                            "maxAmount": 52800000.00
                          },
                          "insuredAmount": 50000000.00,
                          "factors": {
                            "planRate": 0.0010,
                            "zoneCode": "ZONA_5",
                            "zoneFactor": 1.1000,
                            "usageFactor": 1.2500,
                            "vehicleAgeFactor": 1.2000,
                            "driverAge": null,
                            "driverAgeFactor": 1.0000
                          },
                          "breakdown": [
                            { "step": "PLAN_BASE",   "operand": 0.0010, "amount": 50000.00 },
                            { "step": "ZONE",        "operand": 1.1000, "amount": 55000.00 },
                            { "step": "USAGE",       "operand": 1.2500, "amount": 68750.00 },
                            { "step": "VEHICLE_AGE", "operand": 1.2000, "amount": 82500.00 },
                            { "step": "DRIVER_AGE",  "operand": 1.0000, "amount": 82500.00 }
                          ],
                          "monthlyPremium": 82500.00,
                          "taxRate": 0.2100,
                          "taxAmount": 17325.00,
                          "totalAmount": 99825.00
                        }
                        """.formatted(TRANSPORTES_JSON), true))
                .andExpect(content().string(containsString(
                        "\"valuation\":{\"value0km\":110000000.00,\"suggestedAmount\":44000000.00,"
                                + "\"minAmount\":35200000.00,\"maxAmount\":52800000.00}")))
                .andExpect(content().string(containsString("\"insuredAmount\":50000000.00")))
                .andExpect(content().string(containsString(
                        "\"factors\":{\"planRate\":0.0010,\"zoneCode\":\"ZONA_5\",\"zoneFactor\":1.1000,"
                                + "\"usageFactor\":1.2500,\"vehicleAgeFactor\":1.2000,\"driverAge\":null,"
                                + "\"driverAgeFactor\":1.0000}")))
                .andExpect(content().string(containsString(
                        "\"monthlyPremium\":82500.00,\"taxRate\":0.2100,\"taxAmount\":17325.00,"
                                + "\"totalAmount\":99825.00")));
    }

    @Test
    @DisplayName("CA-CALC-03 — Zona 7, edad 70+, Todo riesgo, Corolla Full: 165426.89625 → 165426.90, total 200166.55")
    void caCalc03() throws Exception {
        Map<String, Object> input = input("DNI", "8765432", "AUTO", 2020, 4, "PRIVATE", "JPR720", "ALL_RISK",
                "30590000");
        ResultActions result = calculate(input).andExpect(status().isOk())
                .andExpect(jsonPath("$.factors.zoneCode").value("ZONA_7"))
                .andExpect(jsonPath("$.factors.driverAge").value(72));
        expectBreakdown(result,
                "PLAN_BASE", "0.0045", "137655.00",
                "ZONE", "0.9500", "130772.25",
                "USAGE", "1.0000", "130772.25",
                "VEHICLE_AGE", "1.1000", "143849.48",
                "DRIVER_AGE", "1.1500", "165426.90");
        expectTotals(result, "165426.90", "34739.65", "200166.55");
    }

    @Test
    @DisplayName("CA-CALC-04 — Redondeo de 0,005 hacia arriba: 33604.725 → 33604.73 (HALF_UP), total 40661.72")
    void caCalc04() throws Exception {
        Map<String, Object> input = input("DNI", "35987654", "AUTO", 2013, 1, "COMMERCIAL", "MGZ013",
                "THIRD_PARTY_FULL", "7700000");
        ResultActions result = calculate(input).andExpect(status().isOk());
        expectBreakdown(result,
                "PLAN_BASE", "0.0025", "19250.00",
                "ZONE", "1.1500", "22137.50",
                "USAGE", "1.1000", "24351.25",
                "VEHICLE_AGE", "1.2000", "29221.50",
                "DRIVER_AGE", "1.1500", "33604.73");
        expectTotals(result, "33604.73", "7056.99", "40661.72");
    }

    @Test
    @DisplayName("CA-CALC-05 — Redondeo solo al final: 57280.78125 → 57280.78 (no 57280.79), total 69309.74")
    void caCalc05() throws Exception {
        Map<String, Object> input = input("DNI", "35987654", "AUTO", 2021, 1, "PRIVATE", "MGZ021",
                "THIRD_PARTY_FULL", "16500000");
        ResultActions result = calculate(input).andExpect(status().isOk());
        expectBreakdown(result,
                "PLAN_BASE", "0.0025", "41250.00",
                "ZONE", "1.1500", "47437.50",
                "USAGE", "1.0000", "47437.50",
                "VEHICLE_AGE", "1.0500", "49809.38",
                "DRIVER_AGE", "1.1500", "57280.78");
        expectTotals(result, "57280.78", "12028.96", "69309.74");
    }

    @Test
    @DisplayName("CA-CALC-06 — Empresa, uso agrícola, camioneta: 87346.875 → 87346.88, total 105689.72, driverAge null")
    void caCalc06() throws Exception {
        Map<String, Object> input = input("CUIT", "30-70987654-2", "CAMIONETA", 2016, 25, "AGRICULTURAL",
                "AGP016", "THIRD_PARTY_FULL", "27500000");
        ResultActions result = calculate(input).andExpect(status().isOk())
                .andExpect(jsonPath("$.factors.driverAge").value(nullValue()));
        expectBreakdown(result,
                "PLAN_BASE", "0.0025", "68750.00",
                "ZONE", "1.1000", "75625.00",
                "USAGE", "1.0500", "79406.25",
                "VEHICLE_AGE", "1.1000", "87346.88",
                "DRIVER_AGE", "1.0000", "87346.88");
        expectTotals(result, "87346.88", "18342.84", "105689.72");
    }

    @Test
    @DisplayName("CA-CALC-07 — Zona 6, edad 60–69, moto delivery: ZONA_6, prima 3532.62, total 4274.47")
    void caCalc07() throws Exception {
        Map<String, Object> input = input("DNI", "20111222", "MOTO", 2024, 14, "DELIVERY", "RBZ024", "RC",
                "2588000");
        ResultActions result = calculate(input).andExpect(status().isOk())
                .andExpect(jsonPath("$.factors.zoneCode").value("ZONA_6"));
        expectBreakdown(result,
                "PLAN_BASE", "0.0010", "2588.00",
                "ZONE", "1.0000", "2588.00",
                "USAGE", "1.3000", "3364.40",
                "VEHICLE_AGE", "1.0000", "3364.40",
                "DRIVER_AGE", "1.0500", "3532.62");
        expectTotals(result, "3532.62", "741.85", "4274.47");
    }

    @Test
    @DisplayName("CA-CALC-08 — Vehículo 0 km, edad 30–59: vehicleAge 0, prima 132300.00, total 160083.00")
    void caCalc08() throws Exception {
        Map<String, Object> input = input("DNI", "25456789", "AUTO", 2026, 7, "PRIVATE", "CRZ026", "ALL_RISK",
                "28000000");
        ResultActions result = calculate(input).andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle.vehicleAge").value(0));
        expectBreakdown(result,
                "PLAN_BASE", "0.0045", "126000.00",
                "ZONE", "1.0500", "132300.00",
                "USAGE", "1.0000", "132300.00",
                "VEHICLE_AGE", "1.0000", "132300.00",
                "DRIVER_AGE", "1.0000", "132300.00");
        expectTotals(result, "132300.00", "27783.00", "160083.00");
    }

    // ---------------------------------------------------------------- CLI

    @Test
    @DisplayName("CA-CLI-10 — (b) Tomás Medina (17 años) con IN-1: 422 CUSTOMER_UNDERAGE")
    void caCli10bUnderage() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "45123456");
        calculate(input)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().json("""
                        { "code": "CUSTOMER_UNDERAGE", "message": "El cliente debe ser mayor de 18 años", "fields": [] }
                        """, true));
    }

    @Test
    @DisplayName("CA-CLI-11 — Sofía Acosta (cumple 18 hoy) con IN-1 y RC: 200, driverAge 18, factor 1.3000, total 22424.69")
    void caCli11TurnsEighteenToday() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "44987654");
        input.put("planCode", "RC");
        ResultActions result = calculate(input)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.factors.driverAge").value(18))
                .andExpect(jsonPath("$.factors.zoneCode").value("ZONA_1"))
                .andExpect(content().string(containsString("\"driverAgeFactor\":1.3000")));
        expectTotals(result, "18532.80", "3891.89", "22424.69");
    }

    @Test
    @DisplayName("CA-CLI-12 — Reloj en 21/11/2026: Tomás Medina ya tiene 18; 200, driverAge 18, factor 1.3000, ZONA_2")
    void caCli12TurnsEighteenTomorrow() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-21T10:00:00-03:00"));
        token = obtainToken();
        Map<String, Object> input = in1();
        input.put("documentNumber", "45123456");

        calculate(input)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.factors.driverAge").value(18))
                .andExpect(jsonPath("$.factors.zoneCode").value("ZONA_2"))
                .andExpect(content().string(containsString("\"driverAgeFactor\":1.3000")));
    }

    // ---------------------------------------------------------------- VEH

    @ParameterizedTest(name = "year = {0}")
    @ValueSource(ints = {2009, 2027})
    @DisplayName("CA-VEH-03 — IN-1 con year fuera de 2010…2026: 400 VALIDATION_ERROR con year en INVALID_VALUE")
    void caVeh03YearOutOfRange(int year) throws Exception {
        Map<String, Object> input = in1();
        input.put("year", year);
        expectFieldErrors(calculate(input), """
                [ { "field": "year", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                """);
    }

    @Test
    @DisplayName("CA-VEH-08 — (b) IN-1 con versionId 7 (Polo, desde 2018) y year 2017: 422 VEHICLE_NOT_AVAILABLE")
    void caVeh08bModelNotAvailableThatYear() throws Exception {
        Map<String, Object> input = in1();
        input.put("versionId", 7);
        input.put("year", 2017);
        expectError(calculate(input), 422, "VEHICLE_NOT_AVAILABLE",
                "El vehículo no está disponible para el tipo y año elegidos");
    }

    @Test
    @DisplayName("CA-VEH-09 — IN-1 con vehicleType MOTO (la versión 5 es un AUTO): 422 VEHICLE_NOT_AVAILABLE")
    void caVeh09VersionOfAnotherType() throws Exception {
        Map<String, Object> input = in1();
        input.put("vehicleType", "MOTO");
        expectError(calculate(input), 422, "VEHICLE_NOT_AVAILABLE",
                "El vehículo no está disponible para el tipo y año elegidos");
    }

    @Test
    @DisplayName("CA-VEH-11 — Lucía, MOTO 2024, Wave 110 Base, uso TAXI: 422 USAGE_NOT_ALLOWED")
    void caVeh11UsageNotAllowed() throws Exception {
        Map<String, Object> input = input("DNI", "30123456", "MOTO", 2024, 13, "TAXI", "ABC123", "RC",
                "2250000");
        expectError(calculate(input), 422, "USAGE_NOT_ALLOWED",
                "El tipo de uso no está permitido para el tipo de vehículo");
    }

    @Test
    @DisplayName("CA-VEH-12 — (a) IN-1 con plate \"abc123\": 200 con vehicle.plate = \"ABC123\"")
    void caVeh12aPlateToUpperCase() throws Exception {
        Map<String, Object> input = in1();
        input.put("plate", "abc123");
        calculate(input)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle.plate").value("ABC123"));
    }

    @ParameterizedTest(name = "plate = \"{0}\"")
    @ValueSource(strings = {"AB123CD", "ABC12", "123ABC", "ABC 123"})
    @DisplayName("CA-VEH-13 — Patente con formato inválido: 400 VALIDATION_ERROR con un solo error INVALID_PLATE")
    void caVeh13InvalidPlate(String plate) throws Exception {
        Map<String, Object> input = in1();
        input.put("plate", plate);
        expectFieldErrors(calculate(input), """
                [ { "field": "plate", "code": "INVALID_PLATE", "message": "La patente debe tener el formato ABC123" } ]
                """);
    }

    @Test
    @DisplayName("CA-VEH-14 — IN-1 con plate \"\": 400 VALIDATION_ERROR con un solo error REQUIRED")
    void caVeh14EmptyPlate() throws Exception {
        Map<String, Object> input = in1();
        input.put("plate", "");
        expectFieldErrors(calculate(input), """
                [ { "field": "plate", "code": "REQUIRED", "message": "Completá este campo" } ]
                """);
    }

    @Test
    @DisplayName("CA-VEH-14 — IN-1 sin el campo plate: 400 VALIDATION_ERROR con un solo error REQUIRED")
    void caVeh14MissingPlate() throws Exception {
        Map<String, Object> input = in1();
        input.remove("plate");
        expectFieldErrors(calculate(input), """
                [ { "field": "plate", "code": "REQUIRED", "message": "Completá este campo" } ]
                """);
    }

    // ---------------------------------------------------------------- SUM

    @ParameterizedTest(name = "insuredAmount = {0}")
    @ValueSource(strings = {"8640000", "12960000"})
    @DisplayName("CA-SUM-06 — IN-1 con la suma en los extremos del rango (incluidos): 200")
    void caSum06RangeLimitsIncluded(String insuredAmount) throws Exception {
        Map<String, Object> input = in1();
        input.put("insuredAmount", new BigDecimal(insuredAmount));
        calculate(input)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"insuredAmount\":" + insuredAmount + ".00")));
    }

    @ParameterizedTest(name = "insuredAmount = {0}")
    @ValueSource(strings = {"8639999", "12960001"})
    @DisplayName("CA-SUM-07 — IN-1 con la suma fuera del rango: 422 INSURED_AMOUNT_OUT_OF_RANGE con el mensaje del manual")
    void caSum07OutOfRange(String insuredAmount) throws Exception {
        Map<String, Object> input = in1();
        input.put("insuredAmount", new BigDecimal(insuredAmount));
        expectError(calculate(input), 422, "INSURED_AMOUNT_OUT_OF_RANGE",
                "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000");
    }

    @Test
    @DisplayName("CA-SUM-08 — (b) IN-1 con versionId 901 (sin valuación) y year 2020: 422 NO_VALUATION")
    void caSum08bNoValuation() throws Exception {
        Map<String, Object> input = in1();
        input.put("versionId", 901);
        input.put("year", 2020);
        expectError(calculate(input), 422, "NO_VALUATION", "No hay valuación disponible para este vehículo");
    }

    // ---------------------------------------------------------------- PLAN

    @Test
    @DisplayName("CA-PLAN-02 — IN-2 con ALL_RISK (camión con Todo riesgo): planRate 0.0045, prima 371250.00, total 449212.50")
    void caPlan02TruckWithAllRisk() throws Exception {
        Map<String, Object> input = in2();
        input.put("planCode", "ALL_RISK");
        ResultActions result = calculate(input)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"planRate\":0.0045")));
        expectTotals(result, "371250.00", "77962.50", "449212.50");
    }

    @Test
    @DisplayName("CA-PLAN-03 — IN-1 sin planCode: 400 VALIDATION_ERROR con planCode en REQUIRED")
    void caPlan03MissingPlan() throws Exception {
        Map<String, Object> input = in1();
        input.remove("planCode");
        expectFieldErrors(calculate(input), """
                [ { "field": "planCode", "code": "REQUIRED", "message": "Completá este campo" } ]
                """);
    }

    @Test
    @DisplayName("CA-PLAN-03 — IN-1 con planCode GOLD: 400 VALIDATION_ERROR con planCode en INVALID_VALUE")
    void caPlan03UnknownPlan() throws Exception {
        Map<String, Object> input = in1();
        input.put("planCode", "GOLD");
        expectFieldErrors(calculate(input), """
                [ { "field": "planCode", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                """);
    }

    // ---------------------------------------------------------------- Otros casos de 02-api §6.1

    @Test
    @DisplayName("Body {}: un REQUIRED por cada uno de los 9 campos, todos juntos")
    void emptyBodyAllRequired() throws Exception {
        expectFieldErrors(calculate(Map.of()), """
                [
                  { "field": "documentType",   "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "documentNumber", "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "vehicleType",    "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "year",           "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "versionId",      "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "usageType",      "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "plate",          "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "planCode",       "code": "REQUIRED", "message": "Completá este campo" },
                  { "field": "insuredAmount",  "code": "REQUIRED", "message": "Completá este campo" }
                ]
                """);
    }

    @ParameterizedTest(name = "insuredAmount = {0}")
    @ValueSource(strings = {"0", "-1", "10800000.001"})
    @DisplayName("insuredAmount <= 0 o con más de 2 decimales: 400 VALIDATION_ERROR con INVALID_VALUE (P10)")
    void invalidInsuredAmount(String insuredAmount) throws Exception {
        Map<String, Object> input = in1();
        input.put("insuredAmount", new BigDecimal(insuredAmount));
        expectFieldErrors(calculate(input), """
                [ { "field": "insuredAmount", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                """);
    }

    @Test
    @DisplayName("insuredAmount 1e500000000 (exponente enorme): responde rápido 422 INSURED_AMOUNT_OUT_OF_RANGE")
    void hugePositiveExponentIsOutOfRangeQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> expectError(
                calculateWithRawInsuredAmount("1e500000000"), 422, "INSURED_AMOUNT_OUT_OF_RANGE",
                "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000"));
    }

    @Test
    @DisplayName("insuredAmount 1e-500000000 (escala enorme): responde rápido 400 con insuredAmount en INVALID_VALUE")
    void hugeNegativeExponentIsInvalidValueQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> expectFieldErrors(
                calculateWithRawInsuredAmount("1e-500000000"), """
                        [ { "field": "insuredAmount", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                        """));
    }

    @Test
    @DisplayName("insuredAmount con 2 decimales (10800000.50): se acepta")
    void insuredAmountWithTwoDecimals() throws Exception {
        Map<String, Object> input = in1();
        input.put("insuredAmount", new BigDecimal("10800000.50"));
        calculate(input)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"insuredAmount\":10800000.50")));
    }

    @Test
    @DisplayName("usageType inexistente: 400 VALIDATION_ERROR con usageType en INVALID_VALUE")
    void unknownUsageType() throws Exception {
        Map<String, Object> input = in1();
        input.put("usageType", "SPORT");
        expectFieldErrors(calculate(input), """
                [ { "field": "usageType", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                """);
    }

    @ParameterizedTest(name = "vehicleType = {0}")
    @ValueSource(strings = {"auto", "BICI"})
    @DisplayName("vehicleType que no es exactamente un código de V1: 400 VALIDATION_ERROR con INVALID_VALUE")
    void invalidVehicleType(String vehicleType) throws Exception {
        Map<String, Object> input = in1();
        input.put("vehicleType", vehicleType);
        expectFieldErrors(calculate(input), """
                [ { "field": "vehicleType", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                """);
    }

    @Test
    @DisplayName("documentType \"dni\": INVALID_VALUE y el número no se evalúa")
    void invalidDocumentType() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentType", "dni");
        input.put("documentNumber", "123");
        expectFieldErrors(calculate(input), """
                [ { "field": "documentType", "code": "INVALID_VALUE", "message": "Valor no válido" } ]
                """);
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
            "DNI, 123",
            "DNI, 30.123.456",
            "CUIT, 30-71234567-2"
    })
    @DisplayName("documentNumber con formato inválido: error de campo INVALID_DOCUMENT dentro de VALIDATION_ERROR")
    void invalidDocumentNumber(String documentType, String documentNumber) throws Exception {
        Map<String, Object> input = in1();
        input.put("documentType", documentType);
        input.put("documentNumber", documentNumber);
        expectFieldErrors(calculate(input), """
                [ { "field": "documentNumber", "code": "INVALID_DOCUMENT", "message": "El número de documento no es válido" } ]
                """);
    }

    @Test
    @DisplayName("documentNumber inválido junto con otros errores de campo: se informan todos juntos")
    void invalidDocumentNumberTogetherWithOtherErrors() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "123");
        input.put("year", 2009);
        input.put("plate", "ABC12");
        expectFieldErrors(calculate(input), """
                [
                  { "field": "documentNumber", "code": "INVALID_DOCUMENT", "message": "El número de documento no es válido" },
                  { "field": "year",           "code": "INVALID_VALUE",    "message": "Valor no válido" },
                  { "field": "plate",          "code": "INVALID_PLATE",    "message": "La patente debe tener el formato ABC123" }
                ]
                """);
    }

    @Test
    @DisplayName("year mal formado (\"abc\"): 400 VALIDATION_ERROR con year en INVALID_VALUE")
    void malformedYear() throws Exception {
        Map<String, Object> input = in1();
        input.put("year", "abc");
        calculate(input)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields[0].field").value("year"))
                .andExpect(jsonPath("$.fields[0].code").value("INVALID_VALUE"));
    }

    @Test
    @DisplayName("Cliente inexistente (DNI 11111111): 404 CUSTOMER_NOT_FOUND")
    void customerNotFound() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "11111111");
        expectError(calculate(input), 404, "CUSTOMER_NOT_FOUND", "Cliente no encontrado");
    }

    @Test
    @DisplayName("Los errores de formato van antes que las reglas de negocio: cliente inexistente y patente inválida → 400")
    void formatErrorsBeforeBusinessRules() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "11111111");
        input.put("plate", "ABC12");
        expectFieldErrors(calculate(input), """
                [ { "field": "plate", "code": "INVALID_PLATE", "message": "La patente debe tener el formato ABC123" } ]
                """);
    }

    @Test
    @DisplayName("Orden de reglas: menor de edad y vehículo no disponible → CUSTOMER_UNDERAGE (regla 2 antes que la 3)")
    void underageBeforeVehicleNotAvailable() throws Exception {
        Map<String, Object> input = in1();
        input.put("documentNumber", "45123456");
        input.put("versionId", 7);
        input.put("year", 2017);
        expectError(calculate(input), 422, "CUSTOMER_UNDERAGE", "El cliente debe ser mayor de 18 años");
    }

    @Test
    @DisplayName("Orden de reglas: vehículo no disponible y uso no permitido → VEHICLE_NOT_AVAILABLE (regla 3 antes que la 4)")
    void vehicleNotAvailableBeforeUsageNotAllowed() throws Exception {
        Map<String, Object> input = in1();
        input.put("vehicleType", "MOTO");
        input.put("usageType", "TAXI");
        expectError(calculate(input), 422, "VEHICLE_NOT_AVAILABLE",
                "El vehículo no está disponible para el tipo y año elegidos");
    }

    @Test
    @DisplayName("Orden de reglas: uso no permitido y sin valuación → USAGE_NOT_ALLOWED (regla 4 antes que la 5)")
    void usageNotAllowedBeforeNoValuation() throws Exception {
        Map<String, Object> input = in1();
        input.put("versionId", 901);
        input.put("year", 2020);
        input.put("usageType", "CARGO");
        expectError(calculate(input), 422, "USAGE_NOT_ALLOWED",
                "El tipo de uso no está permitido para el tipo de vehículo");
    }

    @Test
    @DisplayName("Orden de reglas: sin valuación y suma cualquiera → NO_VALUATION (regla 5 antes que la 6)")
    void noValuationBeforeOutOfRange() throws Exception {
        Map<String, Object> input = in1();
        input.put("versionId", 901);
        input.put("year", 2020);
        input.put("insuredAmount", 1);
        expectError(calculate(input), 422, "NO_VALUATION", "No hay valuación disponible para este vehículo");
    }

    @Test
    @DisplayName("Cotizar no guarda nada: sin filas en quotes ni en number_sequences")
    void calculateDoesNotPersist() throws Exception {
        calculate(in1()).andExpect(status().isOk());

        Assertions.assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM quotes", Integer.class)).isZero();
        Assertions.assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM number_sequences", Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("Campos desconocidos (precios enviados por el cliente) se ignoran: el backend recalcula")
    void unknownFieldsAreIgnored() throws Exception {
        Map<String, Object> input = in1();
        input.put("monthlyPremium", 1);
        input.put("totalAmount", 1);
        ResultActions result = calculate(input).andExpect(status().isOk());
        expectTotals(result, "46332.00", "9729.72", "56061.72");
    }

    @Test
    @DisplayName("Falta una tarifa en la base (TAX_RATE): 500 INTERNAL_ERROR, no es un error de usuario")
    void missingTariffIsInternalError() throws Exception {
        jdbcTemplate.update("DELETE FROM tariff_parameters WHERE key = 'TAX_RATE'");

        expectError(calculate(in1()), 500, "INTERNAL_ERROR", "Ocurrió un error inesperado");
    }

    /** Restaura la tarifa que borra {@link #missingTariffIsInternalError()} (03-backend §9). */
    @AfterEach
    void restoreTariffs() {
        jdbcTemplate.update("""
                INSERT INTO tariff_parameters (key, value) VALUES ('TAX_RATE', 0.2100)
                ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value
                """);
    }

    @Test
    @DisplayName("Sin token: 401 UNAUTHENTICATED")
    void withoutToken() throws Exception {
        mockMvc.perform(post(CALCULATE).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(in1())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    // ---------------------------------------------------------------- helpers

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

    private ResultActions calculate(Map<String, Object> body) throws Exception {
        return mockMvc.perform(post(CALCULATE).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    /** IN-1 con {@code insuredAmount} escrito tal cual en el JSON (por ejemplo {@code 1e500000000}). */
    private ResultActions calculateWithRawInsuredAmount(String literal) throws Exception {
        Map<String, Object> input = in1();
        input.remove("insuredAmount");
        String json = objectMapper.writeValueAsString(input);
        String body = json.substring(0, json.length() - 1) + ",\"insuredAmount\":" + literal + "}";
        return mockMvc.perform(post(CALCULATE).contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    /**
     * Verifica cada paso del desglose (step, operand, amount) en el texto de la respuesta, para comprobar también
     * los decimales. {@code rows} son ternas step, operand, amount.
     */
    private static void expectBreakdown(ResultActions result, String... rows) throws Exception {
        String[] steps = new String[rows.length / 3];
        for (int i = 0; i < rows.length; i += 3) {
            steps[i / 3] = rows[i];
            result.andExpect(content().string(containsString(
                    "{\"step\":\"%s\",\"operand\":%s,\"amount\":%s}".formatted(rows[i], rows[i + 1], rows[i + 2]))));
        }
        result.andExpect(jsonPath("$.breakdown[*].step").value(contains(steps)));
    }

    /** {@code monthlyPremium}, {@code taxRate} 0.2100, {@code taxAmount} y {@code totalAmount}, con sus decimales. */
    private static void expectTotals(ResultActions result, String monthlyPremium, String taxAmount,
            String totalAmount) throws Exception {
        result.andExpect(content().string(containsString(
                "\"monthlyPremium\":%s,\"taxRate\":0.2100,\"taxAmount\":%s,\"totalAmount\":%s}"
                        .formatted(monthlyPremium, taxAmount, totalAmount))));
    }

    private static void expectError(ResultActions result, int status, String code, String message) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().json("""
                        { "code": "%s", "message": "%s", "fields": [] }
                        """.formatted(code, message), true));
    }

    /** {@code 400 VALIDATION_ERROR} con exactamente estos errores de campo, en este orden. */
    private static void expectFieldErrors(ResultActions result, String fields) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        { "code": "VALIDATION_ERROR", "message": "Hay datos inválidos", "fields": %s }
                        """.formatted(fields), true));
    }
}
