package ar.com.aseguradora.cotizador.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Prima mensual, impuestos y total (03-backend §5.2, manual 7). Java puro: sin Spring ni base de datos.
 * Multiplicación exacta, sin redondeos intermedios; {@code HALF_UP} a 2 decimales solo al final. Los impuestos se
 * calculan sobre la prima ya redondeada (P2).
 */
public final class PremiumCalculator {

    private static final int AMOUNT_SCALE = 2;

    private PremiumCalculator() {
    }

    /** Pasos del desglose, en el orden en que se multiplican (02-api §6.2). */
    public enum Step {
        PLAN_BASE,
        ZONE,
        USAGE,
        VEHICLE_AGE,
        DRIVER_AGE
    }

    /**
     * Un paso del desglose: {@code operand} es la tasa o el factor del paso y {@code amount} el acumulado sin
     * redondear hasta ese paso, redondeado a 2 decimales solo para informar (P3).
     */
    public record BreakdownLine(Step step, BigDecimal operand, BigDecimal amount) {
    }

    /** Resultado del cálculo. Importes con 2 decimales. */
    public record Premium(BigDecimal monthlyPremium, BigDecimal taxAmount, BigDecimal totalAmount,
            List<BreakdownLine> breakdown) {
    }

    public static Premium calculate(BigDecimal insuredAmount, BigDecimal planRate, BigDecimal zoneFactor,
            BigDecimal usageFactor, BigDecimal vehicleAgeFactor, BigDecimal driverAgeFactor, BigDecimal taxRate) {
        Objects.requireNonNull(insuredAmount, "insuredAmount");
        Objects.requireNonNull(planRate, "planRate");
        Objects.requireNonNull(zoneFactor, "zoneFactor");
        Objects.requireNonNull(usageFactor, "usageFactor");
        Objects.requireNonNull(vehicleAgeFactor, "vehicleAgeFactor");
        Objects.requireNonNull(driverAgeFactor, "driverAgeFactor");
        Objects.requireNonNull(taxRate, "taxRate");

        BigDecimal raw = insuredAmount
                .multiply(planRate)
                .multiply(zoneFactor)
                .multiply(usageFactor)
                .multiply(vehicleAgeFactor)
                .multiply(driverAgeFactor);              // exacto: sin MathContext, sin redondeos intermedios
        BigDecimal monthlyPremium = raw.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        BigDecimal taxAmount = monthlyPremium.multiply(taxRate).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP); // P2
        BigDecimal totalAmount = monthlyPremium.add(taxAmount);

        List<BreakdownLine> breakdown = breakdown(insuredAmount, planRate, zoneFactor, usageFactor,
                vehicleAgeFactor, driverAgeFactor);
        return new Premium(monthlyPremium, taxAmount, totalAmount, breakdown);
    }

    /**
     * Desglose: multiplica en el mismo orden que la prima y redondea cada acumulado solo para informar (P3).
     * También sirve para reconstruir el desglose de una cotización guardada con los factores del snapshot.
     */
    public static List<BreakdownLine> breakdown(BigDecimal insuredAmount, BigDecimal planRate,
            BigDecimal zoneFactor, BigDecimal usageFactor, BigDecimal vehicleAgeFactor, BigDecimal driverAgeFactor) {
        BigDecimal[] operands = {planRate, zoneFactor, usageFactor, vehicleAgeFactor, driverAgeFactor};
        Step[] steps = Step.values();
        List<BreakdownLine> lines = new ArrayList<>(steps.length);
        BigDecimal accumulated = insuredAmount;
        for (int i = 0; i < steps.length; i++) {
            accumulated = accumulated.multiply(operands[i]);
            lines.add(new BreakdownLine(steps[i], operands[i],
                    accumulated.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP)));
        }
        return List.copyOf(lines);
    }
}
