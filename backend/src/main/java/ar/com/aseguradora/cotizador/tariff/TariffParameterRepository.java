package ar.com.aseguradora.cotizador.tariff;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TariffParameterRepository extends JpaRepository<TariffParameter, String> {
}
