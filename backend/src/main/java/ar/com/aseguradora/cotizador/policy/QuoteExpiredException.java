package ar.com.aseguradora.cotizador.policy;

import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.ErrorCode;

/**
 * {@code 422 QUOTE_EXPIRED} al intentar emitir una cotización vencida (E3). Es la única subclase de
 * {@link BusinessException} (03-backend §8) y existe solo para el {@code noRollbackFor} de
 * {@link PolicyService#emit}: el paso a {@code EXPIRED} de la cotización se guarda aunque la emisión falle
 * (03-backend §7.4 paso 3, manual 8.1). {@code GlobalExceptionHandler} la responde como cualquier
 * {@link BusinessException}.
 */
final class QuoteExpiredException extends BusinessException {

    QuoteExpiredException() {
        super(ErrorCode.QUOTE_EXPIRED);
    }
}
