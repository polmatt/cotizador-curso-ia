package ar.com.aseguradora.cotizador.tariff;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Parámetro de tarifa (01-modelo §3.8): {@code TAX_RATE} y {@code COMPANY_DRIVER_FACTOR} (P15). */
@Entity
@Table(name = "tariff_parameters")
public class TariffParameter {

    public static final String TAX_RATE = "TAX_RATE";
    public static final String COMPANY_DRIVER_FACTOR = "COMPANY_DRIVER_FACTOR";

    @Id
    @Column(name = "key", nullable = false, length = 40)
    private String key;

    @Column(name = "value", nullable = false, precision = 7, scale = 4)
    private BigDecimal value;

    protected TariffParameter() {
    }

    public String getKey() {
        return key;
    }

    public BigDecimal getValue() {
        return value;
    }
}
