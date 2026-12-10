package ar.com.aseguradora.cotizador.common;

import java.util.Locale;
import org.springframework.http.HttpStatus;

/**
 * Catálogo de códigos de error de la API (02-api §2.3).
 * Los mensajes con parámetros ({@code [mínimo]}, {@code [máximo]}, {@code [número]}) usan {@code %s}
 * y se completan con los argumentos de {@link BusinessException}.
 */
public enum ErrorCode {

    VALIDATION_ERROR(400, "Hay datos inválidos"),
    INVALID_DOCUMENT(400, "El número de documento no es válido"),
    INVALID_CREDENTIALS(401, "Usuario o contraseña incorrectos"),
    UNAUTHENTICATED(401, "Sesión inválida o vencida"),
    CUSTOMER_NOT_FOUND(404, "Cliente no encontrado"),
    QUOTE_NOT_FOUND(404, "Cotización no encontrada"),
    POLICY_NOT_FOUND(404, "Póliza no encontrada"),
    METHOD_NOT_ALLOWED(405, "Operación no permitida"),
    QUOTE_ALREADY_EMITTED(409, "Esta cotización ya fue emitida (póliza %s)"),
    CUSTOMER_UNDERAGE(422, "El cliente debe ser mayor de 18 años"),
    VEHICLE_NOT_AVAILABLE(422, "El vehículo no está disponible para el tipo y año elegidos"),
    USAGE_NOT_ALLOWED(422, "El tipo de uso no está permitido para el tipo de vehículo"),
    NO_VALUATION(422, "No hay valuación disponible para este vehículo"),
    INSURED_AMOUNT_OUT_OF_RANGE(422, "La suma asegurada debe estar entre $ %s y $ %s"),
    QUOTE_EXPIRED(422, "La cotización está vencida. Generá una nueva"),
    INVALID_START_DATE(422, "La fecha de inicio debe estar entre hoy y los próximos 30 días"),
    NOT_FOUND(404, "Recurso no encontrado"),
    UNSUPPORTED_MEDIA_TYPE(415, "Formato de la petición no soportado"),
    INTERNAL_ERROR(500, "Ocurrió un error inesperado");

    private final int httpStatus;
    private final String messageTemplate;

    ErrorCode(int httpStatus, String messageTemplate) {
        this.httpStatus = httpStatus;
        this.messageTemplate = messageTemplate;
    }

    public HttpStatus status() {
        return HttpStatus.valueOf(httpStatus);
    }

    public String messageTemplate() {
        return messageTemplate;
    }

    /** Mensaje con los parámetros completados (por ejemplo, el número de la póliza). */
    public String message(Object... args) {
        if (args == null || args.length == 0) {
            return messageTemplate;
        }
        return String.format(Locale.ROOT, messageTemplate, args);
    }
}
