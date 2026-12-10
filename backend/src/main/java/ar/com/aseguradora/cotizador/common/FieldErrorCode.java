package ar.com.aseguradora.cotizador.common;

/** Códigos de los errores por campo, {@code fields[].code} (02-api §2.2). */
public enum FieldErrorCode {

    REQUIRED("Completá este campo"),
    INVALID_DOCUMENT("El número de documento no es válido"),
    INVALID_PLATE("La patente debe tener el formato ABC123"),
    INVALID_VALUE("Valor no válido");

    private final String message;

    FieldErrorCode(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
