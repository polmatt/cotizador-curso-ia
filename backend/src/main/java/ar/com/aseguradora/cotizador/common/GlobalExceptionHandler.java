package ar.com.aseguradora.cotizador.common;

import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Traduce las excepciones al formato de error de la API (03-backend §8, 02-api §2). */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Nombre de la restricción UNIQUE de {@code policies.quote_id} (V1__schema.sql). */
    static final String POLICY_QUOTE_UNIQUE_CONSTRAINT = "uq_policies_quote_id";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Set<String> REQUIRED_CONSTRAINTS = Set.of("NotNull", "NotBlank", "NotEmpty");
    private static final Pattern QUOTE_ID_IN_DETAIL = Pattern.compile("\\(quote_id\\)=\\((\\d+)\\)");

    private final ObjectProvider<JdbcTemplate> jdbcTemplate;

    public GlobalExceptionHandler(ObjectProvider<JdbcTemplate> jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException ex) {
        ErrorCode code = ex.getErrorCode();
        if (code == ErrorCode.VALIDATION_ERROR) {
            return validationError(ex.getFields());
        }
        return ResponseEntity.status(code.status()).body(ApiError.of(code, ex.getArgs()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<ApiError.FieldError> fields = new ArrayList<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.add(ApiError.FieldError.of(error.getField(), fieldCode(error.getCode()))));
        ex.getBindingResult().getGlobalErrors()
                .forEach(error -> fields.add(ApiError.FieldError.of(error.getObjectName(), fieldCode(error.getCode()))));
        return validationError(fields);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex) {
        List<ApiError.FieldError> fields = new ArrayList<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String constraint = violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
            fields.add(ApiError.FieldError.of(lastNode(violation.getPropertyPath()), fieldCode(constraint)));
        }
        return validationError(fields);
    }

    /** Validación de parámetros de controllers (Spring 6.1+); equivale a {@link ConstraintViolationException}. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleHandlerMethodValidation(HandlerMethodValidationException ex) {
        List<ApiError.FieldError> fields = new ArrayList<>();
        ex.getParameterValidationResults().forEach(result -> {
            if (result instanceof ParameterErrors errors) {
                errors.getFieldErrors().forEach(error ->
                        fields.add(ApiError.FieldError.of(error.getField(), fieldCode(error.getCode()))));
            } else {
                String name = parameterName(result.getMethodParameter());
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    fields.add(ApiError.FieldError.of(name, fieldCode(lastCode(error))));
                }
            }
        });
        return validationError(fields);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException ex) {
        return validationError(List.of(ApiError.FieldError.of(ex.getParameterName(), FieldErrorCode.REQUIRED)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNotReadable(HttpMessageNotReadableException ex) {
        List<ApiError.FieldError> fields = new ArrayList<>();
        if (ex.getCause() instanceof JsonMappingException mapping) {
            String field = jsonPath(mapping);
            if (StringUtils.hasText(field)) {
                fields.add(ApiError.FieldError.of(field, FieldErrorCode.INVALID_VALUE));
            }
        }
        return validationError(fields);
    }

    /** Parámetro con tipo incorrecto (por ejemplo, {@code year=abc}): el parámetro en {@code INVALID_VALUE}. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return validationError(List.of(ApiError.FieldError.of(ex.getName(), FieldErrorCode.INVALID_VALUE)));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex) {
        return error(ErrorCode.NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return error(ErrorCode.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return error(ErrorCode.UNSUPPORTED_MEDIA_TYPE);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex) {
        if (mentionsConstraint(ex, POLICY_QUOTE_UNIQUE_CONSTRAINT)) {
            Optional<String> policyNumber = existingPolicyNumber(ex);
            if (policyNumber.isEmpty()) {
                log.warn("Violación de {} sin poder identificar la póliza existente", POLICY_QUOTE_UNIQUE_CONSTRAINT, ex);
            }
            return error(ErrorCode.QUOTE_ALREADY_EMITTED, policyNumber.orElse(""));
        }
        log.error("Violación de integridad de datos no esperada", ex);
        return error(ErrorCode.INTERNAL_ERROR);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Error inesperado", ex);
        return error(ErrorCode.INTERNAL_ERROR);
    }

    private static ResponseEntity<ApiError> error(ErrorCode code, Object... args) {
        return ResponseEntity.status(code.status()).body(ApiError.of(code, args));
    }

    private static ResponseEntity<ApiError> validationError(List<ApiError.FieldError> fields) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.validation(withoutRedundantErrors(fields)));
    }

    /**
     * Un campo vacío también falla los formatos ({@code @NotBlank} y {@code @Pattern} a la vez): si un campo es
     * {@code REQUIRED}, ese es su único error. Además se sacan los errores repetidos.
     */
    private static List<ApiError.FieldError> withoutRedundantErrors(List<ApiError.FieldError> fields) {
        Set<String> requiredFields = new HashSet<>();
        for (ApiError.FieldError field : fields) {
            if (FieldErrorCode.REQUIRED.name().equals(field.code())) {
                requiredFields.add(field.field());
            }
        }
        return fields.stream()
                .filter(field -> !requiredFields.contains(field.field())
                        || FieldErrorCode.REQUIRED.name().equals(field.code()))
                .distinct()
                .toList();
    }

    /** {@code @NotNull}, {@code @NotBlank} y {@code @NotEmpty} son {@code REQUIRED}; el resto, {@code INVALID_VALUE}. */
    private static FieldErrorCode fieldCode(String constraint) {
        return constraint != null && REQUIRED_CONSTRAINTS.contains(constraint)
                ? FieldErrorCode.REQUIRED
                : FieldErrorCode.INVALID_VALUE;
    }

    private static String lastCode(MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        return codes == null || codes.length == 0 ? null : codes[codes.length - 1];
    }

    private static String lastNode(Path path) {
        String name = null;
        for (Path.Node node : path) {
            name = node.getName();
        }
        return name;
    }

    private static String parameterName(MethodParameter parameter) {
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && StringUtils.hasText(requestParam.name())) {
            return requestParam.name();
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && StringUtils.hasText(pathVariable.name())) {
            return pathVariable.name();
        }
        return parameter.getParameterName();
    }

    private static String jsonPath(JsonMappingException ex) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference reference : ex.getPath()) {
            if (reference.getFieldName() != null) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(reference.getFieldName());
            } else if (reference.getIndex() >= 0) {
                path.append('[').append(reference.getIndex()).append(']');
            }
        }
        return path.toString();
    }

    private static boolean mentionsConstraint(Throwable ex, String constraint) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException hibernate
                    && constraint.equalsIgnoreCase(hibernate.getConstraintName())) {
                return true;
            }
            if (cause.getMessage() != null && cause.getMessage().contains(constraint)) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }

    /** Busca el número de la póliza ya emitida a partir del detalle del error de PostgreSQL. */
    private Optional<String> existingPolicyNumber(Throwable ex) {
        JdbcTemplate jdbc = jdbcTemplate.getIfAvailable();
        if (jdbc == null) {
            return Optional.empty();
        }
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null) {
                Matcher matcher = QUOTE_ID_IN_DETAIL.matcher(cause.getMessage());
                if (matcher.find()) {
                    long quoteId = Long.parseLong(matcher.group(1));
                    return jdbc.queryForList("SELECT number FROM policies WHERE quote_id = ?", String.class, quoteId)
                            .stream().findFirst();
                }
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return Optional.empty();
    }
}
