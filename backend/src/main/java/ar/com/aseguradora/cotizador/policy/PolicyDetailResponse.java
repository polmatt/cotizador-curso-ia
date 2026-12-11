package ar.com.aseguradora.cotizador.policy;

import ar.com.aseguradora.cotizador.customer.CustomerResponse;
import ar.com.aseguradora.cotizador.quote.QuoteCalculationResponse;
import ar.com.aseguradora.cotizador.quote.QuoteMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * {@code PolicyDetail} (02-api §7.2). Cliente, vehículo, plan, suma asegurada e importes salen de la cotización de
 * origen (E6), con los mismos decimales que en {@code QuoteCalculation}. {@code issuedAt} con el offset argentino.
 */
public record PolicyDetailResponse(
        String number,
        PolicyStatus status,
        LocalDate startDate,
        LocalDate endDate,
        OffsetDateTime issuedAt,
        String quoteNumber,
        CustomerResponse customer,
        QuoteCalculationResponse.Vehicle vehicle,
        QuoteCalculationResponse.Plan plan,
        BigDecimal insuredAmount,
        BigDecimal monthlyPremium,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal totalAmount) {

    /** {@code customer.age} se calcula a {@code today}, como en 02-api §4 y §6.5. */
    static PolicyDetailResponse from(Policy policy, LocalDate today) {
        QuoteCalculationResponse quote = QuoteMapper.toCalculation(policy.getQuote(), today);
        return new PolicyDetailResponse(
                policy.getNumber(),
                policy.getStatus(),
                policy.getStartDate(),
                policy.getEndDate(),
                QuoteMapper.argentineTime(policy.getIssuedAt()),
                policy.getQuote().getNumber(),
                quote.customer(),
                quote.vehicle(),
                quote.plan(),
                quote.insuredAmount(),
                quote.monthlyPremium(),
                quote.taxRate(),
                quote.taxAmount(),
                quote.totalAmount());
    }
}
