package ar.com.aseguradora.cotizador.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyFormatterTest {

    @ParameterizedTest(name = "{0} → {1}")
    @DisplayName("Formatea importes con separador de miles y sin decimales (02-api §2.3)")
    @CsvSource({
        "8640000.00, 8.640.000",
        "12960000.00, 12.960.000",
    })
    void thousands(String amount, String expected) {
        assertThat(MoneyFormatter.thousands(new BigDecimal(amount))).isEqualTo(expected);
    }
}
