package ar.com.aseguradora.cotizador.quote;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Cotizaciones. Toda consulta filtra por {@code producer_id} en la query (03-backend §6.2, Q5): no se busca primero
 * y se compara después.
 */
public interface QuoteRepository extends JpaRepository<Quote, Long> {

    /** Detalle: la cotización del productor, con cliente, localidad, versión, modelo, marca, uso y plan. */
    @EntityGraph(attributePaths = {"customer.location", "version.model.brand", "usageType", "plan"})
    Optional<Quote> findByNumberAndProducerId(String number, Long producerId);

    /** "Mis cotizaciones" (02-api §6.6): de la más reciente a la más antigua; a igual {@code createdAt}, {@code id} desc. */
    @EntityGraph(attributePaths = {"customer", "version.model.brand", "plan"})
    @Query("select q from Quote q where q.producerId = :producerId order by q.createdAt desc, q.id desc")
    List<Quote> findAllForList(@Param("producerId") Long producerId);

    /** Paso a vencida de las cotizaciones del productor (03-backend §7.3, D10, D12). Solo toca {@code CALCULATED}. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Quote q set q.status = ar.com.aseguradora.cotizador.quote.QuoteStatus.EXPIRED
            where q.producerId = :producerId
              and q.status = ar.com.aseguradora.cotizador.quote.QuoteStatus.CALCULATED
              and q.expiresAt < :today
            """)
    int expireOverdue(@Param("producerId") Long producerId, @Param("today") LocalDate today);

    /** El mismo paso a vencida, filtrado además por {@code number} (detalle, 03-backend §7.3). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Quote q set q.status = ar.com.aseguradora.cotizador.quote.QuoteStatus.EXPIRED
            where q.producerId = :producerId
              and q.number = :number
              and q.status = ar.com.aseguradora.cotizador.quote.QuoteStatus.CALCULATED
              and q.expiresAt < :today
            """)
    int expireOverdue(@Param("producerId") Long producerId, @Param("number") String number,
            @Param("today") LocalDate today);

    /**
     * Emitir póliza, paso 1 (03-backend §7.4): {@code SELECT … WHERE number = :n AND producer_id = :p FOR UPDATE}.
     * Bloquea la fila hasta el fin de la transacción: una segunda emisión simultánea espera y después ve
     * {@code EMITTED} (E2). Sin fetch joins, para que el bloqueo sea solo sobre {@code quotes}.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quote q where q.number = :number and q.producerId = :producerId")
    Optional<Quote> findByNumberAndProducerIdForUpdate(@Param("number") String number,
            @Param("producerId") Long producerId);
}
