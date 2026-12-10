package ar.com.aseguradora.cotizador.quote;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * {@code QuoteDetail} (02-api §6.5): {@code QuoteCalculation} más los datos de la cotización guardada, en un solo
 * objeto JSON plano. {@code createdAt} con el offset argentino; {@code policyNumber} solo si está {@code EMITTED}.
 */
public record QuoteDetailResponse(
        String number,
        QuoteStatus status,
        OffsetDateTime createdAt,
        LocalDate quoteDate,
        LocalDate expiresAt,
        String policyNumber,
        @JsonUnwrapped QuoteCalculationResponse calculation) {
}
