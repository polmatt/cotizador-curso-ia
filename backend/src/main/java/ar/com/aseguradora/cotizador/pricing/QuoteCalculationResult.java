package ar.com.aseguradora.cotizador.pricing;

import ar.com.aseguradora.cotizador.catalog.CodeNameResponse;
import ar.com.aseguradora.cotizador.catalog.IdNameResponse;
import ar.com.aseguradora.cotizador.catalog.VehicleType;
import ar.com.aseguradora.cotizador.customer.CustomerResponse;
import ar.com.aseguradora.cotizador.tariff.TariffFactors;
import java.math.BigDecimal;

/**
 * Resultado de {@link QuoteCalculationService} (03-backend §5.3): datos de entrada normalizados, valuación,
 * factores e importes. Tiene todo lo que guarda el snapshot de {@code quotes} (01-modelo §3.10) y se mapea a
 * {@code QuoteCalculation} (02-api §6.2) o se persiste como cotización. No tiene entidades JPA.
 *
 * @param customer      el cliente, con la edad a la fecha de cálculo
 * @param insuredAmount suma asegurada con 2 decimales
 */
public record QuoteCalculationResult(
        CustomerResponse customer,
        Vehicle vehicle,
        PlanSummary plan,
        Valuation valuation,
        BigDecimal insuredAmount,
        TariffFactors factors,
        PremiumCalculator.Premium premium) {

    /** Vehículo cotizado; {@code plate} ya en mayúsculas (P6). */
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

    /** Plan elegido. */
    public record PlanSummary(String code, String name, String description) {
    }

    /** Valor 0 km, suma sugerida y rango (S1–S4). Importes con 2 decimales. */
    public record Valuation(BigDecimal value0km, BigDecimal suggestedAmount, BigDecimal minAmount,
            BigDecimal maxAmount) {
    }
}
