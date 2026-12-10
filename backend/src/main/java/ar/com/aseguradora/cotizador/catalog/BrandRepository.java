package ar.com.aseguradora.cotizador.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrandRepository extends JpaRepository<Brand, Long> {

    /**
     * Marcas con al menos un modelo del tipo con {@code available_from_year <= year}, en orden alfabético
     * (02-api §5, regla V4). El tope {@code year <= año actual} lo controla el service.
     */
    @Query("""
            select distinct b from VehicleModel m join m.brand b
            where m.vehicleType = :vehicleType and m.availableFromYear <= :year
            order by b.name
            """)
    List<Brand> findWithModelsAvailable(@Param("vehicleType") VehicleType vehicleType, @Param("year") Short year);
}
