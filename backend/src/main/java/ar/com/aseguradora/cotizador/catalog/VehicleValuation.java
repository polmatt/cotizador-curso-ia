package ar.com.aseguradora.cotizador.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Valor 0 km de una versión (01-modelo §3.9). Una versión puede no tener fila: regla S6.
 */
@Entity
@Table(name = "vehicle_valuations")
public class VehicleValuation {

    @Id
    @Column(name = "version_id", nullable = false)
    private Long versionId;

    @Column(name = "value_0km", nullable = false, precision = 15, scale = 2)
    private BigDecimal value0km;

    protected VehicleValuation() {
    }

    public Long getVersionId() {
        return versionId;
    }

    public BigDecimal getValue0km() {
        return value0km;
    }
}
