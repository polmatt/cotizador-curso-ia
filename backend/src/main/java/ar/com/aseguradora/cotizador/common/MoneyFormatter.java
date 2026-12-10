package ar.com.aseguradora.cotizador.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formato de importes para mensajes (03-backend §8, 02-api §2.3): {@code 8640000.00} → {@code 8.640.000}. */
public final class MoneyFormatter {

    private MoneyFormatter() {
    }

    /** Importe con separador de miles {@code .} y sin decimales. */
    public static String thousands(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount);
    }
}
