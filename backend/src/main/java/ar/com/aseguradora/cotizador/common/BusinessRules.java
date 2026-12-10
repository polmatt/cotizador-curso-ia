package ar.com.aseguradora.cotizador.common;

import java.math.BigDecimal;

/** Constantes de negocio (03-backend §2). Las tarifas no van acá: están en la base. */
public final class BusinessRules {

    public static final int MIN_VEHICLE_YEAR = 2010;                          // V3
    public static final int MIN_CUSTOMER_AGE = 18;                            // C5
    public static final BigDecimal DEPRECIATION_PER_YEAR = new BigDecimal("0.05"); // S2
    public static final BigDecimal MIN_RESIDUAL_PCT = new BigDecimal("0.30");      // S2
    public static final BigDecimal MIN_RANGE_PCT = new BigDecimal("0.80");         // S3
    public static final BigDecimal MAX_RANGE_PCT = new BigDecimal("1.20");         // S3
    public static final int QUOTE_VALIDITY_DAYS = 15;                         // Q3
    public static final int MAX_START_DATE_DAYS = 30;                         // E4
    public static final int POLICY_TERM_YEARS = 1;                            // E5

    private BusinessRules() {
    }
}
