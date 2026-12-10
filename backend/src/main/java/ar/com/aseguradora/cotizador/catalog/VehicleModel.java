package ar.com.aseguradora.cotizador.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Modelo de vehículo (01-modelo §3.9). */
@Entity
@Table(name = "vehicle_models")
public class VehicleModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 10)
    private VehicleType vehicleType;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "available_from_year", nullable = false)
    private Short availableFromYear;

    protected VehicleModel() {
    }

    /**
     * Regla V4 (01-modelo §3.9): disponible para el año {@code year} si
     * {@code available_from_year <= year <= año actual}.
     */
    public boolean isAvailableFor(int year, int currentYear) {
        return availableFromYear <= year && year <= currentYear;
    }

    public Long getId() {
        return id;
    }

    public Brand getBrand() {
        return brand;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public String getName() {
        return name;
    }

    public int getAvailableFromYear() {
        return availableFromYear;
    }
}
