package ar.com.aseguradora.cotizador.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** {@link PremiumCalculator} (03-backend §5.2, manual 7, decisiones P2 y P3). */
class PremiumCalculatorTest {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.2100");

    @Test
    @DisplayName("CA-CALC-04 — 33604.725 (termina en 5) se redondea HALF_UP a 33604.73; impuestos 7056.99, total 40661.72")
    void caCalc04HalfUp() {
        PremiumCalculator.Premium premium = PremiumCalculator.calculate(new BigDecimal("7700000"),
                new BigDecimal("0.0025"), new BigDecimal("1.1500"), new BigDecimal("1.1000"),
                new BigDecimal("1.2000"), new BigDecimal("1.1500"), TAX_RATE);

        assertThat(premium.monthlyPremium()).isEqualTo(new BigDecimal("33604.73"));
        assertThat(premium.taxAmount()).isEqualTo(new BigDecimal("7056.99"));
        assertThat(premium.totalAmount()).isEqualTo(new BigDecimal("40661.72"));
        assertThat(amounts(premium.breakdown()))
                .containsExactly("19250.00", "22137.50", "24351.25", "29221.50", "33604.73");
    }

    @Test
    @DisplayName("CA-CALC-05 — Redondeo solo al final: 57280.78125 → 57280.78 (no 57280.79); último paso del desglose 57280.78")
    void caCalc05RoundOnlyAtTheEnd() {
        PremiumCalculator.Premium premium = PremiumCalculator.calculate(new BigDecimal("16500000"),
                new BigDecimal("0.0025"), new BigDecimal("1.1500"), new BigDecimal("1.0000"),
                new BigDecimal("1.0500"), new BigDecimal("1.1500"), TAX_RATE);

        assertThat(premium.monthlyPremium()).isEqualTo(new BigDecimal("57280.78"));
        assertThat(premium.taxAmount()).isEqualTo(new BigDecimal("12028.96"));
        assertThat(premium.totalAmount()).isEqualTo(new BigDecimal("69309.74"));
        assertThat(amounts(premium.breakdown()))
                .containsExactly("41250.00", "47437.50", "47437.50", "49809.38", "57280.78");
        assertThat(premium.breakdown()).extracting(PremiumCalculator.BreakdownLine::step).containsExactly(
                PremiumCalculator.Step.PLAN_BASE, PremiumCalculator.Step.ZONE, PremiumCalculator.Step.USAGE,
                PremiumCalculator.Step.VEHICLE_AGE, PremiumCalculator.Step.DRIVER_AGE);
        assertThat(premium.breakdown()).extracting(line -> line.operand().toPlainString())
                .containsExactly("0.0025", "1.1500", "1.0000", "1.0500", "1.1500");
    }

    @Test
    @DisplayName("P2 — Impuestos sobre la prima redondeada, con HALF_UP: 2.496 → 2.50; 2.50 × 0,21 = 0.525 → 0.53 "
            + "(sobre la prima sin redondear serían 0.52; con HALF_EVEN, también 0.52)")
    void taxOverRoundedPremiumHalfUp() {
        PremiumCalculator.Premium premium = PremiumCalculator.calculate(new BigDecimal("2496"),
                new BigDecimal("0.0010"), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, TAX_RATE);

        assertThat(premium.monthlyPremium()).isEqualTo(new BigDecimal("2.50"));
        assertThat(premium.taxAmount()).isEqualTo(new BigDecimal("0.53"));
        assertThat(premium.totalAmount()).isEqualTo(new BigDecimal("3.03"));
    }

    private static List<String> amounts(List<PremiumCalculator.BreakdownLine> breakdown) {
        return breakdown.stream().map(line -> line.amount().toPlainString()).toList();
    }
}
