package ar.com.aseguradora.cotizador.tariff;

import java.math.BigDecimal;

/**
 * Tasas y factores vigentes para un cálculo (03-backend §5.2). Son los valores que se guardan en el snapshot de la
 * cotización (01-modelo §3.10, Q2, P15). {@code driverAge} es {@code null} para empresas.
 */
public record TariffFactors(
        BigDecimal planRate,
        String zoneCode,
        BigDecimal zoneFactor,
        BigDecimal usageFactor,
        BigDecimal vehicleAgeFactor,
        Integer driverAge,
        BigDecimal driverAgeFactor,
        BigDecimal taxRate) {
}
