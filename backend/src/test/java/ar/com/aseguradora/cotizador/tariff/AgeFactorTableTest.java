package ar.com.aseguradora.cotizador.tariff;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link AgeFactorTable} con los tramos de 05-datos-iniciales §7 (manual 7.5 y 7.6). */
class AgeFactorTableTest {

    /** {@code driver_age_factors} (05 §7). */
    private static final AgeFactorTable DRIVER_AGE_FACTORS = new AgeFactorTable(List.of(
            bracket(18, 24, "1.3000"),
            bracket(25, 29, "1.1500"),
            bracket(30, 59, "1.0000"),
            bracket(60, 69, "1.0500"),
            bracket(70, null, "1.1500")));

    /** {@code vehicle_age_factors} (05 §7). */
    private static final AgeFactorTable VEHICLE_AGE_FACTORS = new AgeFactorTable(List.of(
            bracket(0, 2, "1.0000"),
            bracket(3, 5, "1.0500"),
            bracket(6, 10, "1.1000"),
            bracket(11, null, "1.2000")));

    /** {@code tariff_parameters.COMPANY_DRIVER_FACTOR} (05 §7). */
    private static final BigDecimal COMPANY_DRIVER_FACTOR = new BigDecimal("1.0000");

    @ParameterizedTest(name = "{0} años → {1}")
    @CsvSource({
            "18, 1.30",
            "24, 1.30",
            "25, 1.15",
            "29, 1.15",
            "30, 1.00",
            "59, 1.00",
            "60, 1.05",
            "69, 1.05",
            "70, 1.15",
            "95, 1.15"
    })
    @DisplayName("CA-CALC-09 — Factor de edad del conductor por tramos (persona física)")
    void caCalc09DriverAgeFactor(int age, String expected) {
        assertThat(AgeFactorTable.driverFactor(age, DRIVER_AGE_FACTORS, COMPANY_DRIVER_FACTOR))
                .hasValueSatisfying(factor -> assertThat(factor).isEqualByComparingTo(expected));
    }

    @Test
    @DisplayName("CA-CALC-09 — Empresa (sin edad): factor 1.00 (COMPANY_DRIVER_FACTOR)")
    void caCalc09CompanyDriverFactor() {
        assertThat(AgeFactorTable.driverFactor(null, DRIVER_AGE_FACTORS, COMPANY_DRIVER_FACTOR))
                .hasValueSatisfying(factor -> assertThat(factor).isEqualByComparingTo("1.00"));
    }

    @ParameterizedTest(name = "{0} años → {1}")
    @CsvSource({
            "0, 1.00",
            "2, 1.00",
            "3, 1.05",
            "5, 1.05",
            "6, 1.10",
            "10, 1.10",
            "11, 1.20",
            "16, 1.20"
    })
    @DisplayName("CA-CALC-10 — Factor de antigüedad del vehículo por tramos")
    void caCalc10VehicleAgeFactor(int age, String expected) {
        assertThat(VEHICLE_AGE_FACTORS.factorFor(age))
                .hasValueSatisfying(factor -> assertThat(factor).isEqualByComparingTo(expected));
    }

    @Test
    @DisplayName("Una edad que ningún tramo contiene no tiene factor (error de datos)")
    void ageOutsideAllBrackets() {
        assertThat(DRIVER_AGE_FACTORS.factorFor(17)).isEmpty();
    }

    private static AgeFactorTable.Bracket bracket(int minAge, Integer maxAge, String factor) {
        return new AgeFactorTable.Bracket(minAge, maxAge, new BigDecimal(factor));
    }
}
