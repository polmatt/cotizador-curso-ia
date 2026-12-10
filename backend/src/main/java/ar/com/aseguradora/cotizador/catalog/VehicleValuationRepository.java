package ar.com.aseguradora.cotizador.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

/** Valor 0 km por versión; la clave es {@code version_id}. */
public interface VehicleValuationRepository extends JpaRepository<VehicleValuation, Long> {
}
