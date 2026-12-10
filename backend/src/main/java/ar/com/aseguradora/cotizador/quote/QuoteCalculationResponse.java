package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.catalog.CodeNameResponse;
import ar.com.aseguradora.cotizador.catalog.IdNameResponse;
import ar.com.aseguradora.cotizador.catalog.VehicleType;
import ar.com.aseguradora.cotizador.customer.CustomerResponse;
import ar.com.aseguradora.cotizador.pricing.PremiumCalculator;
import ar.com.aseguradora.cotizador.pricing.QuoteCalculationResult;
import ar.com.aseguradora.cotizador.tariff.TariffFactors;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * {@code QuoteCalculation}, la respuesta de Cotizar (02-api §6.2). Importes con 2 decimales; tasas, factores y
 * operandos con 4 (02-api §1). {@code factors.driverAge} es {@code null} para empresas.
 */
public record QuoteCalculationResponse(
        CustomerResponse customer,
        Vehicle vehicle,
        Plan plan,
        Valuation valuation,
        BigDecimal insuredAmount,
        Factors factors,
        List<BreakdownStep> breakdown,
        BigDecimal monthlyPremium,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount) {

    private static final int AMOUNT_SCALE = 2;
    private static final int RATE_SCALE = 4;

    public record Vehicle(
            VehicleType vehicleType,
            int year,
            int vehicleAge,
            IdNameResponse brand,
            IdNameResponse model,
            IdNameResponse version,
            CodeNameResponse usageType,
            String plate) {
    }

    public record Plan(String code, String name, String description) {
    }

    public record Valuation(BigDecimal value0km, BigDecimal suggestedAmount, BigDecimal minAmount,
            BigDecimal maxAmount) {
    }

    public record Factors(
            BigDecimal planRate,
            String zoneCode,
            BigDecimal zoneFactor,
            BigDecimal usageFactor,
            BigDecimal vehicleAgeFactor,
            Integer driverAge,
            BigDecimal driverAgeFactor) {
    }

    /** Paso del desglose: {@code amount} redondeado a 2 decimales solo para mostrar (P3). */
    public record BreakdownStep(PremiumCalculator.Step step, BigDecimal operand, BigDecimal amount) {
    }

    public static QuoteCalculationResponse from(QuoteCalculationResult result) {
        QuoteCalculationResult.Vehicle vehicle = result.vehicle();
        QuoteCalculationResult.PlanSummary plan = result.plan();
        QuoteCalculationResult.Valuation valuation = result.valuation();
        TariffFactors factors = result.factors();
        PremiumCalculator.Premium premium = result.premium();
        return new QuoteCalculationResponse(
                result.customer(),
                new Vehicle(vehicle.vehicleType(), vehicle.year(), vehicle.vehicleAge(), vehicle.brand(),
                        vehicle.model(), vehicle.version(), vehicle.usageType(), vehicle.plate()),
                new Plan(plan.code(), plan.name(), plan.description()),
                new Valuation(amount(valuation.value0km()), amount(valuation.suggestedAmount()),
                        amount(valuation.minAmount()), amount(valuation.maxAmount())),
                amount(result.insuredAmount()),
                new Factors(rate(factors.planRate()), factors.zoneCode(), rate(factors.zoneFactor()),
                        rate(factors.usageFactor()), rate(factors.vehicleAgeFactor()), factors.driverAge(),
                        rate(factors.driverAgeFactor())),
                premium.breakdown().stream()
                        .map(line -> new BreakdownStep(line.step(), rate(line.operand()), amount(line.amount())))
                        .toList(),
                amount(premium.monthlyPremium()),
                rate(factors.taxRate()),
                amount(premium.taxAmount()),
                amount(premium.totalAmount()));
    }

    private static BigDecimal amount(BigDecimal value) {
        return value.setScale(AMOUNT_SCALE, RoundingMode.UNNECESSARY);
    }

    private static BigDecimal rate(BigDecimal value) {
        return value.setScale(RATE_SCALE, RoundingMode.UNNECESSARY);
    }
}
