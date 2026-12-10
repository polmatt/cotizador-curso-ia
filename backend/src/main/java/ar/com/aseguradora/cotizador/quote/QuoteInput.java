package ar.com.aseguradora.cotizador.quote;

import java.math.BigDecimal;

/**
 * Datos de entrada de Cotizar y de Guardar (02-api §6.1). Nunca trae precios ni factores (D9): los campos
 * desconocidos se ignoran. Los códigos son {@code String} para que un valor desconocido sea {@code INVALID_VALUE}
 * y no un error de deserialización. La validación la hace {@code QuoteCalculationService}.
 */
public record QuoteInput(
        String documentType,
        String documentNumber,
        String vehicleType,
        Integer year,
        Long versionId,
        String usageType,
        String plate,
        String planCode,
        BigDecimal insuredAmount) {
}
