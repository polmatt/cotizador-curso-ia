package ar.com.aseguradora.cotizador.customer;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /** Búsqueda por documento (regla C1). El número tiene que venir normalizado. Trae la localidad en la misma query. */
    @EntityGraph(attributePaths = "location")
    Optional<Customer> findByDocumentTypeAndDocumentNumber(DocumentType documentType, String documentNumber);
}
