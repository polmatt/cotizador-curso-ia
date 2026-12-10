package ar.com.aseguradora.cotizador.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Etapa 0: traducción de excepciones al formato de error (03-backend §8). */
class GlobalExceptionHandlerTest extends ApiTestBase {

    private static final String INSERT_QUOTE = """
            INSERT INTO quotes (number, status, producer_id, customer_id, created_at, quote_date, expires_at,
                vehicle_type, vehicle_year, version_id, usage_type_code, plate, plan_code, value_0km, vehicle_age,
                suggested_amount, min_amount, max_amount, insured_amount, plan_rate, zone_code, zone_factor,
                usage_factor, vehicle_age_factor, driver_age, driver_age_factor, monthly_premium, tax_rate,
                tax_amount, total_amount)
            VALUES ('COT-2026-000001', 'EMITTED', 1, 1, TIMESTAMPTZ '2026-11-20 10:00:00-03', DATE '2026-11-20',
                DATE '2026-12-05', 'AUTO', 2018, 5, 'PRIVATE', 'ABC123', 'THIRD_PARTY_FULL', 18000000.00, 8,
                10800000.00, 8640000.00, 12960000.00, 10800000.00, 0.0025, 'ZONA_1', 1.2000, 1.0000, 1.1000, 22,
                1.3000, 46332.00, 0.2100, 9729.72, 56061.72)
            """;

    private static final String INSERT_POLICY = """
            INSERT INTO policies (number, quote_id, status, start_date, end_date, issued_at, issue_date)
            VALUES (?, 1, 'ACTIVE', DATE '2026-11-20', DATE '2027-11-20', TIMESTAMPTZ '2026-11-20 10:00:00-03',
                DATE '2026-11-20')
            """;

    @Autowired
    private GlobalExceptionHandler handler;

    @Test
    @DisplayName("La violación de UNIQUE (policies.quote_id) es 409 QUOTE_ALREADY_EMITTED con el número de la póliza existente")
    void duplicatedPolicyIsQuoteAlreadyEmitted() {
        jdbcTemplate.update(INSERT_QUOTE);
        jdbcTemplate.update(INSERT_POLICY, "POL-2026-000001");
        DataIntegrityViolationException ex = catchThrowableOfType(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_POLICY, "POL-2026-000002"));

        ResponseEntity<ApiError> response = handler.handleDataIntegrity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isEqualTo(new ApiError("QUOTE_ALREADY_EMITTED",
                "Esta cotización ya fue emitida (póliza POL-2026-000001)", List.of()));
    }

    @Test
    @DisplayName("Otra violación de integridad es 500 INTERNAL_ERROR")
    void otherIntegrityViolationIsInternalError() {
        jdbcTemplate.update(INSERT_QUOTE);
        DataIntegrityViolationException ex = catchThrowableOfType(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_QUOTE));

        ResponseEntity<ApiError> response = handler.handleDataIntegrity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo(
                new ApiError("INTERNAL_ERROR", "Ocurrió un error inesperado", List.of()));
    }

    @Test
    @DisplayName("BusinessException responde con el status y el mensaje de su código, completando los parámetros")
    void businessException() {
        ResponseEntity<ApiError> response = handler.handleBusiness(new BusinessException(
                ErrorCode.INSURED_AMOUNT_OUT_OF_RANGE, "8.640.000", "12.960.000"));

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(response.getBody()).isEqualTo(new ApiError("INSURED_AMOUNT_OUT_OF_RANGE",
                "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000", List.of()));
    }

    @Test
    @DisplayName("Un parámetro obligatorio ausente es 400 VALIDATION_ERROR con el campo en REQUIRED")
    void missingParameter() {
        ResponseEntity<ApiError> response = handler.handleMissingParameter(
                new MissingServletRequestParameterException("documentNumber", "String"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(new ApiError("VALIDATION_ERROR", "Hay datos inválidos",
                List.of(new ApiError.FieldError("documentNumber", "REQUIRED", "Completá este campo"))));
    }

    @Test
    @DisplayName("Un parámetro con tipo incorrecto es 400 VALIDATION_ERROR con el parámetro en INVALID_VALUE")
    void typeMismatchIsInvalidValue() throws NoSuchMethodException {
        MethodParameter parameter = MethodParameter.forExecutable(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("endpointWithYear", int.class), 0);
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", int.class, "year", parameter, new NumberFormatException("For input string: \"abc\""));

        ResponseEntity<ApiError> response = handler.handleTypeMismatch(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(new ApiError("VALIDATION_ERROR", "Hay datos inválidos",
                List.of(new ApiError.FieldError("year", "INVALID_VALUE", "Valor no válido"))));
    }

    @Test
    @DisplayName("Ruta inexistente con token: 404 NOT_FOUND (no 500)")
    void unknownRouteIsNotFound() throws Exception {
        mockMvc.perform(get("/api/no-existe").header(HttpHeaders.AUTHORIZATION, bearer(obtainToken())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.fields").isEmpty());
    }

    @Test
    @DisplayName("POST /api/auth/login con Content-Type text/plain: 415 UNSUPPORTED_MEDIA_TYPE (no 500)")
    void unsupportedMediaType() throws Exception {
        mockMvc.perform(post(LOGIN_PATH).contentType(MediaType.TEXT_PLAIN).content("hola"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"))
                .andExpect(jsonPath("$.message").value("Formato de la petición no soportado"))
                .andExpect(jsonPath("$.fields").isEmpty());
    }

    /** Solo para construir el {@link MethodParameter} del test de tipo incorrecto. */
    @SuppressWarnings("unused")
    private static void endpointWithYear(int year) {
    }
}
