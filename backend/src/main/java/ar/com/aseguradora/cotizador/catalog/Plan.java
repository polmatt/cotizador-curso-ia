package ar.com.aseguradora.cotizador.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Plan de cobertura (01-modelo §3.7, reglas P1 y P2). */
@Entity
@Table(name = "plans")
public class Plan {

    @Id
    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "description", nullable = false, length = 200)
    private String description;

    @Column(name = "monthly_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal monthlyRate;

    @Column(name = "display_order", nullable = false)
    private Short displayOrder;

    protected Plan() {
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getMonthlyRate() {
        return monthlyRate;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
