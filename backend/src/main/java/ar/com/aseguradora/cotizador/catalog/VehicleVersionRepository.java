package ar.com.aseguradora.cotizador.catalog;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleVersionRepository extends JpaRepository<VehicleVersion, Long> {

    /** Versiones del modelo por {@code display_order} (02-api §5). */
    List<VehicleVersion> findByModelIdOrderByDisplayOrderAsc(Long modelId);

    /** La versión con su modelo, en la misma query. */
    @EntityGraph(attributePaths = "model")
    @Query("select v from VehicleVersion v where v.id = :id")
    Optional<VehicleVersion> findWithModelById(@Param("id") Long id);
}
