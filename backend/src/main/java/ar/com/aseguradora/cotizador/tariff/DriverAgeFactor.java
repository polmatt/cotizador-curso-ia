package ar.com.aseguradora.cotizador.tariff;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Tramo de factor por edad del conductor, solo personas físicas (01-modelo §3.8, manual 7.6).
 * {@code max_age} nulo: sin tope. El factor de empresa está en {@code tariff_parameters}.
 */
@Entity
@Table(name = "driver_age_factors")
public class DriverAgeFactor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "min_age", nullable = false)
    private Short minAge;

    @Column(name = "max_age")
    private Short maxAge;

    @Column(name = "factor", nullable = false, precision = 7, scale = 4)
    private BigDecimal factor;

    protected DriverAgeFactor() {
    }

    public Long getId() {
        return id;
    }

    public int getMinAge() {
        return minAge;
    }

    public Integer getMaxAge() {
        return maxAge == null ? null : maxAge.intValue();
    }

    public BigDecimal getFactor() {
        return factor;
    }
}
