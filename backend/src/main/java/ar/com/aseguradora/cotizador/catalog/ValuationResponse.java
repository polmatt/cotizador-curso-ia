package ar.com.aseguradora.cotizador.catalog;

import java.math.BigDecimal;

/** Suma asegurada sugerida y rango (02-api §5, {@code GET /api/valuations}). Importes con 2 decimales. */
public record ValuationResponse(
        Long versionId,
        int year,
        int vehicleAge,
        BigDecimal value0km,
        BigDecimal suggestedAmount,
        BigDecimal minAmount,
        BigDecimal maxAmount) {
}
