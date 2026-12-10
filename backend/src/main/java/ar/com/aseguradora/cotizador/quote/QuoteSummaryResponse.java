package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.catalog.VehicleType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Elemento de "Mis cotizaciones" ({@code QuoteListItem}, 02-api §6.6). {@code customerName} es "nombre apellido"
 * para personas físicas y la razón social para empresas.
 */
public record QuoteSummaryResponse(
        String number,
        OffsetDateTime createdAt,
        QuoteStatus status,
        String customerName,
        VehicleType vehicleType,
        String brandName,
        String modelName,
        String planName,
        BigDecimal totalAmount) {
}
