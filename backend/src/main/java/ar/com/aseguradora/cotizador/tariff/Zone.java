package ar.com.aseguradora.cotizador.tariff;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Zona de riesgo con su factor (01-modelo §3.2, manual 7.3). */
@Entity
@Table(name = "zones")
public class Zone {

    @Id
    @Column(name = "code", nullable = false, length = 10)
    private String code;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "factor", nullable = false, precision = 7, scale = 4)
    private BigDecimal factor;

    protected Zone() {
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getFactor() {
        return factor;
    }
}
