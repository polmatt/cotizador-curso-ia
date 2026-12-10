package ar.com.aseguradora.cotizador.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsageTypeRepository extends JpaRepository<UsageType, String> {

    /** Usos permitidos para el tipo de vehículo, por {@code display_order} (02-api §5, regla V5). */
    @Query("""
            select u from UsageType u join u.vehicleTypes vt
            where vt = :vehicleType
            order by u.displayOrder
            """)
    List<UsageType> findAllowedFor(@Param("vehicleType") VehicleType vehicleType);
}
