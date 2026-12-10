package ar.com.aseguradora.cotizador.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleModelRepository extends JpaRepository<VehicleModel, Long> {

    /**
     * Modelos de la marca y el tipo con {@code available_from_year <= year}, en orden alfabético
     * (02-api §5, regla V4). El tope {@code year <= año actual} lo controla el service.
     */
    List<VehicleModel> findByBrandIdAndVehicleTypeAndAvailableFromYearLessThanEqualOrderByNameAsc(
            Long brandId, VehicleType vehicleType, Short year);
}
