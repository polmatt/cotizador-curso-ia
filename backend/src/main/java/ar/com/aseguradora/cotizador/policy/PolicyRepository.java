package ar.com.aseguradora.cotizador.policy;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Pólizas. Se buscan con un join a su cotización filtrando {@code q.producer_id} en la query (03-backend §6.2, E10):
 * no se busca primero y se compara después.
 */
public interface PolicyRepository extends JpaRepository<Policy, Long> {

    /**
     * Detalle: {@code WHERE p.number = :number AND q.producer_id = :producerId}, con la cotización y lo necesario
     * para armar cliente, vehículo y plan.
     */
    @EntityGraph(attributePaths = {
            "quote.customer.location", "quote.version.model.brand", "quote.usageType", "quote.plan"})
    @Query("select p from Policy p join p.quote q where p.number = :number and q.producerId = :producerId")
    Optional<Policy> findByNumberAndProducerId(@Param("number") String number, @Param("producerId") Long producerId);

    /** Número de la póliza de una cotización del productor (como máximo una, E2). */
    @Query("""
            select p.number from Policy p join p.quote q
            where q.number = :quoteNumber and q.producerId = :producerId
            """)
    Optional<String> findNumberByQuoteNumberAndProducerId(@Param("quoteNumber") String quoteNumber,
            @Param("producerId") Long producerId);

    /** Paso a vencida al ver el detalle (03-backend §7.3, 8.2, D10, D12): el día de fin todavía es válido. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Policy p set p.status = ar.com.aseguradora.cotizador.policy.PolicyStatus.EXPIRED
            where p.id = :id
              and p.status = ar.com.aseguradora.cotizador.policy.PolicyStatus.ACTIVE
              and p.endDate < :today
            """)
    int expireOverdue(@Param("id") Long id, @Param("today") LocalDate today);
}
