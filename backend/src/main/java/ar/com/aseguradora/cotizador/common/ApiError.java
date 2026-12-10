package ar.com.aseguradora.cotizador.common;

import java.util.List;

/** Cuerpo de todas las respuestas de error: {@code { code, message, fields }} (02-api §2.1, D11). */
public record ApiError(String code, String message, List<FieldError> fields) {

    public ApiError {
        fields = fields == null ? List.of() : List.copyOf(fields);
    }

    public static ApiError of(ErrorCode errorCode, Object... args) {
        return new ApiError(errorCode.name(), errorCode.message(args), List.of());
    }

    public static ApiError validation(List<FieldError> fields) {
        return new ApiError(ErrorCode.VALIDATION_ERROR.name(), ErrorCode.VALIDATION_ERROR.message(), fields);
    }

    /** Error de un campo: {@code { field, code, message }} (02-api §2.2). */
    public record FieldError(String field, String code, String message) {

        public static FieldError of(String field, FieldErrorCode code) {
            return new FieldError(field, code.name(), code.message());
        }
    }
}
