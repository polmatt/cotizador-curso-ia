package ar.com.aseguradora.cotizador.customer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Etapa 2: formato de DNI y CUIT (03-backend §4.1, reglas C3 y C4). Unitario, sin Spring. */
class DocumentValidatorTest {

    @ParameterizedTest(name = "CA-CLI-14 — isValidCuit(\"{0}\") = false")
    @ValueSource(strings = {"20000000010", "20-00000001-5", "20000000019"})
    @DisplayName("CA-CLI-14 — Prefijo 2000000001: el dígito calculado da 10, el CUIT es inválido")
    void caCli14CheckDigitTenIsInvalid(String cuit) {
        assertThat(DocumentValidator.isValidCuit(cuit)).isFalse();
    }

    @Test
    @DisplayName("CA-CLI-14 — isValidCuit(\"30709876542\") = true")
    void caCli14ValidCuit() {
        assertThat(DocumentValidator.isValidCuit("30709876542")).isTrue();
    }

    @ParameterizedTest(name = "isValidCuit(\"{0}\") = true")
    @ValueSource(strings = {"30-71234567-1", "30712345671", "20-12345678-6", "30-70987654-2", "3071234567-1",
        "30-712345671"})
    @DisplayName("CUIT con dígito verificador correcto, con o sin guiones")
    void validCuits(String cuit) {
        assertThat(DocumentValidator.isValidCuit(cuit)).isTrue();
    }

    @Test
    @DisplayName("Resto 0: r = 11 → dígito verificador 0")
    void remainderZeroGivesCheckDigitZero() {
        // 20-00000006-?: suma = 2·5 + 6·2 = 22 → 22 mod 11 = 0 → r = 11 → dv = 0.
        assertThat(DocumentValidator.isValidCuit("20-00000006-0")).isTrue();
        assertThat(DocumentValidator.isValidCuit("20-00000006-1")).isFalse();
    }

    @ParameterizedTest(name = "isValidCuit(\"{0}\") = false")
    @ValueSource(strings = {"30-71234567-2", "3071234567", "30-7123456-71", "307123456711", "30 71234567 1",
        "30.71234567.1", "3O712345671", "30--71234567-1"})
    @DisplayName("CUIT con dígito verificador incorrecto o formato inválido")
    void invalidCuits(String cuit) {
        assertThat(DocumentValidator.isValidCuit(cuit)).isFalse();
    }

    @ParameterizedTest(name = "isValidCuit({0}) = false")
    @NullAndEmptySource
    @DisplayName("CUIT nulo o vacío")
    void nullOrEmptyCuit(String cuit) {
        assertThat(DocumentValidator.isValidCuit(cuit)).isFalse();
    }

    @ParameterizedTest(name = "isValidDni(\"{0}\") = true")
    @ValueSource(strings = {"30123456", "8765432"})
    @DisplayName("DNI de 7 u 8 dígitos")
    void validDnis(String dni) {
        assertThat(DocumentValidator.isValidDni(dni)).isTrue();
    }

    @ParameterizedTest(name = "isValidDni(\"{0}\") = false")
    @ValueSource(strings = {"123456", "123456789", "30.123.456", "3012345A", "30 123 456", " 30123456", "30-123456"})
    @DisplayName("DNI con otra cantidad de dígitos, con puntos, espacios, guiones o letras")
    void invalidDnis(String dni) {
        assertThat(DocumentValidator.isValidDni(dni)).isFalse();
    }

    @ParameterizedTest(name = "isValidDni({0}) = false")
    @NullAndEmptySource
    @DisplayName("DNI nulo o vacío")
    void nullOrEmptyDni(String dni) {
        assertThat(DocumentValidator.isValidDni(dni)).isFalse();
    }

    @ParameterizedTest(name = "normalizeCuit(\"{0}\") = {1}")
    @CsvSource({"30-71234567-1, 30712345671", "30712345671, 30712345671"})
    @DisplayName("normalizeCuit saca los guiones")
    void normalizeCuit(String cuit, String expected) {
        assertThat(DocumentValidator.normalizeCuit(cuit)).isEqualTo(expected);
    }
}
