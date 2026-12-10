package ar.com.aseguradora.cotizador.pricing;

import ar.com.aseguradora.cotizador.common.BusinessRules;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Valuación del vehículo (03-backend §5.1, reglas S1–S4). Java puro: sin Spring ni base de datos.
 *
 * <pre>
 * antigüedad = today.year − vehicleYear
 * porcentaje = max(1 − 0,05 × antigüedad, 0,30)
 * sugerido   = redondearAMiles(value0km × porcentaje)
 * mínimo     = redondearAMiles(sugerido × 0,80)   // sobre el sugerido ya redondeado (P1)
 * máximo     = redondearAMiles(sugerido × 1,20)
 * </pre>
 */
public final class ValuationCalculator {

    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
    private static final int AMOUNT_SCALE = 2;

    private ValuationCalculator() {
    }

    /** Resultado de la valuación. Importes con 2 decimales. */
    public record Valuation(int vehicleAge, BigDecimal suggested, BigDecimal min, BigDecimal max) {
    }

    public static Valuation calculate(BigDecimal value0km, int vehicleYear, LocalDate today) {
        Objects.requireNonNull(value0km, "value0km");
        Objects.requireNonNull(today, "today");
        int vehicleAge = today.getYear() - vehicleYear;
        BigDecimal percentage = BigDecimal.ONE
                .subtract(BusinessRules.DEPRECIATION_PER_YEAR.multiply(BigDecimal.valueOf(vehicleAge)))
                .max(BusinessRules.MIN_RESIDUAL_PCT);
        BigDecimal suggested = roundToThousands(value0km.multiply(percentage));
        BigDecimal min = roundToThousands(suggested.multiply(BusinessRules.MIN_RANGE_PCT));
        BigDecimal max = roundToThousands(suggested.multiply(BusinessRules.MAX_RANGE_PCT));
        return new Valuation(vehicleAge, suggested, min, max);
    }

    /** {@code x.divide(1000).setScale(0, HALF_UP).multiply(1000).setScale(2)} (03-backend §5.1). */
    static BigDecimal roundToThousands(BigDecimal amount) {
        return amount.divide(THOUSAND)
                .setScale(0, RoundingMode.HALF_UP)
                .multiply(THOUSAND)
                .setScale(AMOUNT_SCALE);
    }
}
