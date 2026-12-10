package ar.com.aseguradora.cotizador.common;

import java.util.List;

/**
 * Única excepción de negocio (03-backend §8). Con {@link #validation(List)} también lleva los errores por campo de
 * un {@code VALIDATION_ERROR} que valida un service (por ejemplo, el {@code QuoteInput}, 02-api §6.1).
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final transient Object[] args;
    private final transient List<ApiError.FieldError> fields;

    public BusinessException(ErrorCode errorCode, Object... args) {
        this(errorCode, List.of(), args);
    }

    private BusinessException(ErrorCode errorCode, List<ApiError.FieldError> fields, Object... args) {
        super(errorCode.message(args));
        this.errorCode = errorCode;
        this.args = args == null ? new Object[0] : args.clone();
        this.fields = List.copyOf(fields);
    }

    /** {@code 400 VALIDATION_ERROR} con todos los errores por campo juntos (02-api §2.1). */
    public static BusinessException validation(List<ApiError.FieldError> fields) {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, fields);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Object[] getArgs() {
        return args.clone();
    }

    public List<ApiError.FieldError> getFields() {
        return fields;
    }
}
