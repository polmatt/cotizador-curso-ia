package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.catalog.CodeNameResponse;
import ar.com.aseguradora.cotizador.catalog.IdNameResponse;
import ar.com.aseguradora.cotizador.catalog.VehicleModel;
import ar.com.aseguradora.cotizador.catalog.VehicleVersion;
import ar.com.aseguradora.cotizador.common.ClockConfig;
import ar.com.aseguradora.cotizador.customer.Customer;
import ar.com.aseguradora.cotizador.customer.CustomerResponse;
import ar.com.aseguradora.cotizador.pricing.PremiumCalculator;
import ar.com.aseguradora.cotizador.pricing.QuoteCalculationResult;
import ar.com.aseguradora.cotizador.tariff.TariffFactors;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Convierte una {@link Quote} guardada en los DTOs de 02-api §6.5 y §6.6. También lo usa {@code PolicyDetail}
 * (02-api §7.2), que toma cliente, vehículo, plan e importes de su cotización (E6).
 */
public final class QuoteMapper {

    private static final int AMOUNT_SCALE = 2;

    private QuoteMapper() {
    }

    /** {@code QuoteDetail} (02-api §6.5): {@code policyNumber} solo si está {@code EMITTED}. */
    static QuoteDetailResponse toDetail(Quote quote, String policyNumber, LocalDate today) {
        return new QuoteDetailResponse(
                quote.getNumber(),
                quote.getStatus(),
                argentineTime(quote.getCreatedAt()),
                quote.getQuoteDate(),
                quote.getExpiresAt(),
                policyNumber,
                toCalculation(quote, today));
    }

    /**
     * La parte {@code QuoteCalculation} de una cotización guardada. Valuación, factores, desglose e importes salen
     * del snapshot (Q2): el desglose se reconstruye con los factores guardados (03-backend §5.2).
     * {@code customer.age} se calcula a {@code today} (02-api §4, §6.5); la edad usada en el cálculo es
     * {@code factors.driverAge}, del snapshot.
     */
    public static QuoteCalculationResponse toCalculation(Quote quote, LocalDate today) {
        VehicleVersion version = quote.getVersion();
        VehicleModel model = version.getModel();
        QuoteCalculationResult.Vehicle vehicle = new QuoteCalculationResult.Vehicle(
                quote.getVehicleType(),
                quote.getVehicleYear(),
                quote.getVehicleAge(),
                new IdNameResponse(model.getBrand().getId(), model.getBrand().getName()),
                new IdNameResponse(model.getId(), model.getName()),
                new IdNameResponse(version.getId(), version.getName()),
                new CodeNameResponse(quote.getUsageType().getCode(), quote.getUsageType().getName()),
                quote.getPlate());
        TariffFactors factors = new TariffFactors(
                quote.getPlanRate(),
                quote.getZoneCode(),
                quote.getZoneFactor(),
                quote.getUsageFactor(),
                quote.getVehicleAgeFactor(),
                quote.getDriverAge(),
                quote.getDriverAgeFactor(),
                quote.getTaxRate());
        PremiumCalculator.Premium premium = new PremiumCalculator.Premium(
                quote.getMonthlyPremium(),
                quote.getTaxAmount(),
                quote.getTotalAmount(),
                PremiumCalculator.breakdown(quote.getInsuredAmount(), quote.getPlanRate(), quote.getZoneFactor(),
                        quote.getUsageFactor(), quote.getVehicleAgeFactor(), quote.getDriverAgeFactor()));
        QuoteCalculationResult result = new QuoteCalculationResult(
                CustomerResponse.from(quote.getCustomer(), today),
                vehicle,
                new QuoteCalculationResult.PlanSummary(quote.getPlan().getCode(), quote.getPlan().getName(),
                        quote.getPlan().getDescription()),
                new QuoteCalculationResult.Valuation(quote.getValue0km(), quote.getSuggestedAmount(),
                        quote.getMinAmount(), quote.getMaxAmount()),
                quote.getInsuredAmount(),
                factors,
                premium);
        return QuoteCalculationResponse.from(result);
    }

    /** Elemento de "Mis cotizaciones". */
    static QuoteSummaryResponse toSummary(Quote quote) {
        VehicleModel model = quote.getVersion().getModel();
        return new QuoteSummaryResponse(
                quote.getNumber(),
                argentineTime(quote.getCreatedAt()),
                quote.getStatus(),
                customerName(quote.getCustomer()),
                quote.getVehicleType(),
                model.getBrand().getName(),
                model.getName(),
                quote.getPlan().getName(),
                amount(quote.getTotalAmount()));
    }

    /** "Nombre apellido" para personas físicas; razón social para empresas (02-api §6.6). */
    private static String customerName(Customer customer) {
        return customer.isCompany()
                ? customer.getBusinessName()
                : customer.getFirstName() + " " + customer.getLastName();
    }

    /** Instante con el offset de la hora argentina: {@code 2026-11-20T10:00:00-03:00} (README §4). */
    public static OffsetDateTime argentineTime(Instant instant) {
        return instant.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }

    private static BigDecimal amount(BigDecimal value) {
        return value.setScale(AMOUNT_SCALE, RoundingMode.UNNECESSARY);
    }
}
