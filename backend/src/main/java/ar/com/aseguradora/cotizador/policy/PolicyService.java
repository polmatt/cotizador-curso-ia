package ar.com.aseguradora.cotizador.policy;

import ar.com.aseguradora.cotizador.common.ApiError;
import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.BusinessRules;
import ar.com.aseguradora.cotizador.common.ClockConfig;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import ar.com.aseguradora.cotizador.common.FieldErrorCode;
import ar.com.aseguradora.cotizador.numbering.NumberSequenceService;
import ar.com.aseguradora.cotizador.numbering.SequenceType;
import ar.com.aseguradora.cotizador.quote.Quote;
import ar.com.aseguradora.cotizador.quote.QuoteRepository;
import ar.com.aseguradora.cotizador.quote.QuoteStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de pólizas: emitir y ver (02-api §7, 03-backend §7.4, manual E1–E10, 8.2). */
@Service
public class PolicyService {

    private final QuoteRepository quotes;
    private final PolicyRepository policies;
    private final NumberSequenceService numberSequenceService;
    private final Clock clock;

    public PolicyService(QuoteRepository quotes, PolicyRepository policies,
            NumberSequenceService numberSequenceService, Clock clock) {
        this.quotes = quotes;
        this.policies = policies;
        this.numberSequenceService = numberSequenceService;
        this.clock = clock;
    }

    /**
     * Emitir póliza (03-backend §7.4, 02-api §7.1). Las validaciones van en el orden de 02-api §7.1. Si la
     * cotización está vencida, su paso a {@code EXPIRED} se guarda aunque la emisión falle: por eso
     * {@code noRollbackFor} (manual 8.1). No hay aprobación de supervisor (E7).
     */
    @Transactional(noRollbackFor = QuoteExpiredException.class)
    public PolicyDetailResponse emit(String quoteNumber, long producerId, LocalDate startDate) {
        // 02-api §7.1 #1: antes de buscar la cotización.
        if (startDate == null) {
            throw BusinessException.validation(List.of(ApiError.FieldError.of("startDate", FieldErrorCode.REQUIRED)));
        }

        // Un solo instante, truncado a segundos (02-api §1): issued_at, issue_date, "hoy" y el año del número
        // salen de la misma lectura del reloj (01-modelo §3.11).
        Instant issuedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        LocalDate today = LocalDate.ofInstant(issuedAt, ClockConfig.ZONE);

        // 1. FOR UPDATE filtrando por producer_id (03-backend §6.2): inexistente o de otro, el mismo 404 (Q5, E10).
        Quote quote = quotes.findByNumberAndProducerIdForUpdate(quoteNumber, producerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUOTE_NOT_FOUND));

        // 2. Ya emitida (E2): 409 con el número de la póliza existente.
        if (quote.getStatus() == QuoteStatus.EMITTED) {
            String existing = policies.findNumberByQuoteNumberAndProducerId(quoteNumber, producerId)
                    .orElseThrow(() -> new IllegalStateException("Cotización EMITTED sin póliza: " + quoteNumber));
            throw new BusinessException(ErrorCode.QUOTE_ALREADY_EMITTED, existing);
        }

        // 3. Vencida (E3, D10): se guarda EXPIRED y no se revierte.
        if (quote.getStatus() == QuoteStatus.EXPIRED) {
            throw new QuoteExpiredException();
        }
        if (quote.getExpiresAt().isBefore(today)) {
            quote.markExpired();
            throw new QuoteExpiredException();
        }

        // 4. Fecha de inicio entre hoy y hoy + 30 días, extremos incluidos (E4).
        if (startDate.isBefore(today) || startDate.isAfter(today.plusDays(BusinessRules.MAX_START_DATE_DAYS))) {
            throw new BusinessException(ErrorCode.INVALID_START_DATE);
        }

        // 5. Número con el año de emisión (E9, 03-backend §7.2).
        String number = numberSequenceService.next(SequenceType.POL, today.getYear());

        // 6. Póliza ACTIVE (E8) con vigencia de 1 año (E5, P4).
        Policy policy = policies.save(Policy.active(number, quote, startDate, issuedAt, today));

        // 7. La cotización queda EMITTED (E8).
        quote.markEmitted();

        // 8. PolicyDetail (201).
        return PolicyDetailResponse.from(policy, today);
    }

    /**
     * Detalle de póliza (02-api §7.3). Primero la pasa a {@code EXPIRED} si {@code endDate < hoy} y lo guarda (8.2,
     * D12): por eso no es {@code readOnly}. Inexistente o de otro productor: {@code POLICY_NOT_FOUND} (E10).
     */
    @Transactional
    public PolicyDetailResponse get(String number, long producerId) {
        LocalDate today = LocalDate.now(clock);
        Policy policy = find(number, producerId);
        if (policies.expireOverdue(policy.getId(), today) > 0) {
            // El UPDATE limpia el contexto de persistencia: se vuelve a leer con el estado guardado.
            policy = find(number, producerId);
        }
        return PolicyDetailResponse.from(policy, today);
    }

    private Policy find(String number, long producerId) {
        return policies.findByNumberAndProducerId(number, producerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POLICY_NOT_FOUND));
    }
}
