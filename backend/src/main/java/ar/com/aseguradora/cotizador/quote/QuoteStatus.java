package ar.com.aseguradora.cotizador.quote;

/** Estados de una cotización (01-modelo, CHECK {@code quote_status}; manual 8.1). */
public enum QuoteStatus {
    CALCULATED,
    EMITTED,
    EXPIRED
}
