package ar.com.aseguradora.cotizador.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<Plan, String> {

    /** Todos los planes por {@code display_order}: RC, THIRD_PARTY_FULL, ALL_RISK (02-api §5). */
    List<Plan> findAllByOrderByDisplayOrderAsc();
}
