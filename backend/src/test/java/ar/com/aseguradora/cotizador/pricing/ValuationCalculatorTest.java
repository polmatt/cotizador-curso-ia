package ar.com.aseguradora.cotizador.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link ValuationCalculator} (03-backend §5.1, reglas S1–S4). "Hoy" = 20/11/2026. */
class ValuationCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);
    private static final BigDecimal ETIOS_BASE_0KM = new BigDecimal("22000000.00");

    @ParameterizedTest(name = "{0}: {1} años → sugerido {2}, mín. {3}, máx. {4}")
    @CsvSource({
            "2013, 13, 7700000.00, 6160000.00, 9240000.00",
            "2012, 14, 6600000.00, 5280000.00, 7920000.00",
            "2010, 16, 6600000.00, 5280000.00, 7920000.00"
    })
    @DisplayName("CA-SUM-03 — Piso del 30 %: Etios Base (22.000.000) con años 2013, 2012 y 2010")
    void caSum03MinimumResidualPercentage(int year, int expectedAge, String suggested, String min, String max) {
        ValuationCalculator.Valuation valuation = ValuationCalculator.calculate(ETIOS_BASE_0KM, year, TODAY);

        assertThat(valuation.vehicleAge()).isEqualTo(expectedAge);
        assertThat(valuation.suggested()).isEqualTo(new BigDecimal(suggested));
        assertThat(valuation.min()).isEqualTo(new BigDecimal(min));
        assertThat(valuation.max()).isEqualTo(new BigDecimal(max));
    }

    @Test
    @DisplayName("S4 — Redondeo HALF_UP a miles: 2.587.500 → 2.588.000 y el rango sobre el sugerido redondeado (P1)")
    void roundsHalfUpToThousandsAndRangeOverRoundedSuggested() {
        ValuationCalculator.Valuation valuation =
                ValuationCalculator.calculate(new BigDecimal("2875000.00"), 2024, TODAY);

        assertThat(valuation.vehicleAge()).isEqualTo(2);
        assertThat(valuation.suggested()).isEqualTo(new BigDecimal("2588000.00"));
        assertThat(valuation.min()).isEqualTo(new BigDecimal("2070000.00"));
        assertThat(valuation.max()).isEqualTo(new BigDecimal("3106000.00"));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "2587500, 2588000.00",
            "2587499.99, 2587000.00",
            "2070400, 2070000.00",
            "3105600, 3106000.00",
            "10800000.0000, 10800000.00"
    })
    @DisplayName("S4 — redondearAMiles con HALF_UP y 2 decimales")
    void roundToThousands(String amount, String expected) {
        assertThat(ValuationCalculator.roundToThousands(new BigDecimal(amount)))
                .isEqualTo(new BigDecimal(expected));
    }

    @Test
    @DisplayName("S2 — Vehículo 0 km: 100 % del valor 0 km")
    void newVehicleKeepsFullValue() {
        ValuationCalculator.Valuation valuation =
                ValuationCalculator.calculate(new BigDecimal("28000000.00"), 2026, TODAY);

        assertThat(valuation.vehicleAge()).isZero();
        assertThat(valuation.suggested()).isEqualTo(new BigDecimal("28000000.00"));
        assertThat(valuation.min()).isEqualTo(new BigDecimal("22400000.00"));
        assertThat(valuation.max()).isEqualTo(new BigDecimal("33600000.00"));
    }
}
