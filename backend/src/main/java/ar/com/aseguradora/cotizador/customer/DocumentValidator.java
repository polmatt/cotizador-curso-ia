package ar.com.aseguradora.cotizador.customer;

import java.util.regex.Pattern;

/**
 * Formato de los documentos (03-backend §4.1, reglas C3 y C4, decisiones P5 y P7).
 * Java puro, sin Spring: se prueba con tests unitarios.
 */
public final class DocumentValidator {

    /** DNI: 7 u 8 dígitos, sin puntos ni espacios (C3, P5). */
    private static final Pattern DNI = Pattern.compile("^[0-9]{7,8}$");

    /** CUIT: con o sin guiones en las posiciones 2 y 10 (C4). */
    private static final Pattern CUIT = Pattern.compile("^[0-9]{2}-?[0-9]{8}-?[0-9]$");

    /** Pesos del dígito verificador del CUIT (P7). */
    private static final int[] CUIT_WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private DocumentValidator() {
    }

    public static boolean isValidDni(String number) {
        return number != null && DNI.matcher(number).matches();
    }

    /** Formato y dígito verificador (03-backend §4.1). */
    public static boolean isValidCuit(String number) {
        if (number == null || !CUIT.matcher(number).matches()) {
            return false;
        }
        String digits = normalizeCuit(number);
        int sum = 0;
        for (int i = 0; i < CUIT_WEIGHTS.length; i++) {
            sum += Character.digit(digits.charAt(i), 10) * CUIT_WEIGHTS[i];
        }
        int r = 11 - (sum % 11);
        if (r == 10) {
            return false;
        }
        int checkDigit = r == 11 ? 0 : r;
        return checkDigit == Character.digit(digits.charAt(10), 10);
    }

    /** CUIT sin guiones, como se guarda en {@code customers.document_number}. */
    public static String normalizeCuit(String number) {
        return number.replace("-", "");
    }
}
