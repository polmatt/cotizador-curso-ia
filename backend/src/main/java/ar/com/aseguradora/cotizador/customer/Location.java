package ar.com.aseguradora.cotizador.customer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Localidad con su zona de riesgo (01-modelo §3.3, regla C7). */
@Entity
@Table(name = "locations")
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "province", nullable = false, length = 50)
    private String province;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "zone_code", nullable = false, length = 10)
    private String zoneCode;

    protected Location() {
    }

    public Long getId() {
        return id;
    }

    public String getProvince() {
        return province;
    }

    public String getName() {
        return name;
    }

    public String getZoneCode() {
        return zoneCode;
    }
}
