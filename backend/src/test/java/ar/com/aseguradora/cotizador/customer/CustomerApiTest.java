package ar.com.aseguradora.cotizador.customer;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.com.aseguradora.cotizador.support.ApiTestBase;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Etapa 2: búsqueda de clientes (06 §3, 02-api §4, 03-backend §4.1–4.2). Autenticado como Ana Torres. */
class CustomerApiTest extends ApiTestBase {

    private static final String CUSTOMERS = "/api/customers";
    private static final String INVALID_DOCUMENT_MESSAGE = "El número de documento no es válido";

    private String token;

    @BeforeEach
    void login() throws Exception {
        token = obtainToken();
    }

    @Test
    @DisplayName("CA-CLI-01 — DNI 30123456: 200, Lucía Fernández, persona física de 22 años en CABA (ZONA_1)")
    void caCli01PersonByDni() throws Exception {
        find("DNI", "30123456")
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.customerType").value("PERSON"))
                .andExpect(jsonPath("$.firstName").value("Lucía"))
                .andExpect(jsonPath("$.lastName").value("Fernández"))
                .andExpect(jsonPath("$.birthDate").value("2004-03-15"))
                .andExpect(jsonPath("$.age").value(22))
                .andExpect(jsonPath("$.businessName").value(nullValue()))
                .andExpect(jsonPath("$.location.name").value("CABA"))
                .andExpect(jsonPath("$.location.province").value("CABA"))
                .andExpect(jsonPath("$.location.zoneCode").value("ZONA_1"));
    }

    @Test
    @DisplayName("CA-CLI-01 — La respuesta es exactamente el CustomerResponse de 02-api §4")
    void caCli01ExactResponse() throws Exception {
        find("DNI", "30123456")
                .andExpect(status().isOk())
                .andExpect(content().json("""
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
                        """, true));
    }

    @Test
    @DisplayName("CA-CLI-02 — CUIT 30-71234567-1: 200, Transportes del Litoral S.A., empresa con el CUIT normalizado y ZONA_5")
    void caCli02CompanyByCuitWithHyphens() throws Exception {
        find("CUIT", "30-71234567-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerType").value("COMPANY"))
                .andExpect(jsonPath("$.businessName").value("Transportes del Litoral S.A."))
                .andExpect(jsonPath("$.documentNumber").value("30712345671"))
                .andExpect(jsonPath("$.firstName").value(nullValue()))
                .andExpect(jsonPath("$.lastName").value(nullValue()))
                .andExpect(jsonPath("$.birthDate").value(nullValue()))
                .andExpect(jsonPath("$.age").value(nullValue()))
                .andExpect(jsonPath("$.location.zoneCode").value("ZONA_5"));
    }

    @Test
    @DisplayName("CA-CLI-02 — Los campos de persona física se envían como null (no se omiten)")
    void caCli02NullFieldsArePresent() throws Exception {
        find("CUIT", "30-71234567-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasKey("firstName")))
                .andExpect(jsonPath("$", hasKey("lastName")))
                .andExpect(jsonPath("$", hasKey("birthDate")))
                .andExpect(jsonPath("$", hasKey("age")));
    }

    @Test
    @DisplayName("CA-CLI-03 — CUIT 30712345671 (sin guiones): 200, el mismo cliente que CA-CLI-02 (id = 5)")
    void caCli03CuitWithoutHyphens() throws Exception {
        find("CUIT", "30712345671")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.businessName").value("Transportes del Litoral S.A."))
                .andExpect(jsonPath("$.documentNumber").value("30712345671"));
    }

    @Test
    @DisplayName("CA-CLI-04 — CUIT 30-71234567-2 (dígito verificador incorrecto): 400 INVALID_DOCUMENT")
    void caCli04WrongCheckDigit() throws Exception {
        expectInvalidDocument(find("CUIT", "30-71234567-2"));
    }

    @ParameterizedTest(name = "CA-CLI-05 — CUIT {0}")
    @ValueSource(strings = {"3071234567", "30-7123456-71"})
    @DisplayName("CA-CLI-05 — CUIT de 10 dígitos o con guiones mal ubicados: 400 INVALID_DOCUMENT")
    void caCli05MalformedCuit(String cuit) throws Exception {
        expectInvalidDocument(find("CUIT", cuit));
    }

    @ParameterizedTest(name = "CA-CLI-06 — DNI {0}")
    @ValueSource(strings = {"123456", "123456789", "30.123.456", "3012345A"})
    @DisplayName("CA-CLI-06 — DNI de 6 o 9 dígitos, con puntos o con letras: 400 INVALID_DOCUMENT")
    void caCli06MalformedDni(String dni) throws Exception {
        expectInvalidDocument(find("DNI", dni));
    }

    @Test
    @DisplayName("CA-CLI-07 — DNI 8765432 (7 dígitos): 200, Jorge Pereyra, 72 años, ZONA_7")
    void caCli07SevenDigitDni() throws Exception {
        find("DNI", "8765432")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jorge"))
                .andExpect(jsonPath("$.lastName").value("Pereyra"))
                .andExpect(jsonPath("$.age").value(72))
                .andExpect(jsonPath("$.location.zoneCode").value("ZONA_7"));
    }

    @Test
    @DisplayName("CA-CLI-08 — DNI 11111111 (formato válido, no existe): 404 CUSTOMER_NOT_FOUND")
    void caCli08DniNotFound() throws Exception {
        find("DNI", "11111111")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado"))
                .andExpect(jsonPath("$.fields").isEmpty());
    }

    @Test
    @DisplayName("CA-CLI-09 — CUIT 20-12345678-6 (dígito verificador válido, no existe): 404 CUSTOMER_NOT_FOUND")
    void caCli09CuitNotFound() throws Exception {
        find("CUIT", "20-12345678-6")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado"));
    }

    @Test
    @DisplayName("CA-CLI-10 — (a) Tomás Medina (DNI 45123456, 17 años): GET /api/customers responde 200 con age = 17")
    void caCli10aUnderageCustomerIsReturned() throws Exception {
        find("DNI", "45123456")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Tomás"))
                .andExpect(jsonPath("$.lastName").value("Medina"))
                .andExpect(jsonPath("$.birthDate").value("2008-11-21"))
                .andExpect(jsonPath("$.age").value(17));
    }

    @Test
    @DisplayName("CA-CLI-13 — Raúl Benítez (DNI 20111222): 200, Mar del Plata, ZONA_6, 66 años")
    void caCli13MarDelPlata() throws Exception {
        find("DNI", "20111222")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location.name").value("Mar del Plata"))
                .andExpect(jsonPath("$.location.zoneCode").value("ZONA_6"))
                .andExpect(jsonPath("$.age").value(66));
    }

    @Test
    @DisplayName("La edad se calcula a hoy: con el reloj en 21/11/2026, Tomás Medina tiene 18")
    void ageIsCalculatedWithTheClock() throws Exception {
        clock.setInstant(OffsetDateTime.parse("2026-11-21T10:00:00-03:00"));
        token = obtainToken();

        find("DNI", "45123456")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(18));
    }

    @Test
    @DisplayName("Sofía Acosta cumple 18 hoy: age = 18")
    void birthdayToday() throws Exception {
        find("DNI", "44987654")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.age").value(18));
    }

    @Test
    @DisplayName("CUIT 30709876542 (Agro Pampa S.R.L.): 200")
    void secondCompany() throws Exception {
        find("CUIT", "30709876542")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(6))
                .andExpect(jsonPath("$.businessName").value("Agro Pampa S.R.L."))
                .andExpect(jsonPath("$.location.zoneCode").value("ZONA_3"));
    }

    @Test
    @DisplayName("Falta documentNumber: 400 VALIDATION_ERROR con documentNumber en REQUIRED")
    void missingDocumentNumber() throws Exception {
        perform(get(CUSTOMERS).param("documentType", "DNI"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Hay datos inválidos"))
                .andExpect(jsonPath("$.fields.length()").value(1))
                .andExpect(jsonPath("$.fields[0].field").value("documentNumber"))
                .andExpect(jsonPath("$.fields[0].code").value("REQUIRED"))
                .andExpect(jsonPath("$.fields[0].message").value("Completá este campo"));
    }

    @Test
    @DisplayName("Faltan los dos parámetros: 400 VALIDATION_ERROR con los dos en REQUIRED")
    void missingBothParameters() throws Exception {
        perform(get(CUSTOMERS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields[*].field", containsInAnyOrder("documentType", "documentNumber")))
                .andExpect(jsonPath("$.fields[*].code", containsInAnyOrder("REQUIRED", "REQUIRED")));
    }

    @Test
    @DisplayName("documentType vacío: 400 VALIDATION_ERROR con un solo error, documentType en REQUIRED")
    void blankDocumentType() throws Exception {
        find("", "30123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.length()").value(1))
                .andExpect(jsonPath("$.fields[0].field").value("documentType"))
                .andExpect(jsonPath("$.fields[0].code").value("REQUIRED"));
    }

    @ParameterizedTest(name = "documentType {0}")
    @ValueSource(strings = {"dni", "LE", "CUIL"})
    @DisplayName("documentType distinto de DNI o CUIT: 400 VALIDATION_ERROR con documentType en INVALID_VALUE")
    void invalidDocumentType(String documentType) throws Exception {
        find(documentType, "30123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.length()").value(1))
                .andExpect(jsonPath("$.fields[0].field").value("documentType"))
                .andExpect(jsonPath("$.fields[0].code").value("INVALID_VALUE"))
                .andExpect(jsonPath("$.fields[0].message").value("Valor no válido"));
    }

    @Test
    @DisplayName("Sin token: 401 UNAUTHENTICATED")
    void withoutToken() throws Exception {
        mockMvc.perform(get(CUSTOMERS).param("documentType", "DNI").param("documentNumber", "30123456"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("POST /api/customers: 405 METHOD_NOT_ALLOWED")
    void postIsMethodNotAllowed() throws Exception {
        perform(post(CUSTOMERS))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    private ResultActions find(String documentType, String documentNumber) throws Exception {
        return perform(get(CUSTOMERS).param("documentType", documentType).param("documentNumber", documentNumber));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private static void expectInvalidDocument(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DOCUMENT"))
                .andExpect(jsonPath("$.message").value(INVALID_DOCUMENT_MESSAGE))
                .andExpect(jsonPath("$.fields").isEmpty());
    }
}
