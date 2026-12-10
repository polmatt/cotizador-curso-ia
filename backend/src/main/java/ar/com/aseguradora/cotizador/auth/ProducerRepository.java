package ar.com.aseguradora.cotizador.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProducerRepository extends JpaRepository<Producer, Long> {

    /** Búsqueda exacta: el email se guarda en minúsculas y el service lo normaliza antes de buscar. */
    Optional<Producer> findByEmail(String email);
}
