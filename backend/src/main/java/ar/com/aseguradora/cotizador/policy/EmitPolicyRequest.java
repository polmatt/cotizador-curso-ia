package ar.com.aseguradora.cotizador.policy;

import java.time.LocalDate;

/**
 * Cuerpo de {@code POST /api/quotes/{number}/policy} (02-api §7.1). Si falta {@code startDate} es
 * {@code 400 VALIDATION_ERROR} con {@code REQUIRED}; si no es una fecha ISO ({@code "abc"}), {@code INVALID_VALUE}
 * (03-backend §8).
 */
public record EmitPolicyRequest(LocalDate startDate) {
}
