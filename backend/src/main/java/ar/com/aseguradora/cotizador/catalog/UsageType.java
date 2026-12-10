package ar.com.aseguradora.cotizador.catalog;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * Tipo de uso (01-modelo §3.5) con los tipos de vehículo que lo permiten
 * ({@code usage_type_vehicle_types}, 01-modelo §3.6, regla V5).
 */
@Entity
@Table(name = "usage_types")
public class UsageType {

    @Id
    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "factor", nullable = false, precision = 7, scale = 4)
    private BigDecimal factor;

    @Column(name = "display_order", nullable = false)
    private Short displayOrder;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "usage_type_vehicle_types", joinColumns = @JoinColumn(name = "usage_type_code"))
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 10)
    private Set<VehicleType> vehicleTypes = new HashSet<>();

    protected UsageType() {
    }

    /** Regla V5: el uso está permitido para ese tipo de vehículo. */
    public boolean isAllowedFor(VehicleType vehicleType) {
        return vehicleTypes.contains(vehicleType);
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

    public int getDisplayOrder() {
        return displayOrder;
    }

    public Set<VehicleType> getVehicleTypes() {
        return vehicleTypes.isEmpty() ? EnumSet.noneOf(VehicleType.class) : EnumSet.copyOf(vehicleTypes);
    }
}
