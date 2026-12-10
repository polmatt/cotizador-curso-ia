package ar.com.aseguradora.cotizador.numbering;

import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Correlativos por tipo y por año, compartidos entre productores (03-backend §7.2, D7, P8). Se ejecuta
 * <strong>dentro</strong> de la transacción que inserta la cotización o la póliza: el bloqueo de fila hace que dos
 * guardados simultáneos reciban números distintos y consecutivos, y si la transacción se revierte el número no se
 * consume.
 */
@Service
public class NumberSequenceService {

    private final JdbcTemplate jdbcTemplate;

    public NumberSequenceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Siguiente número del tipo y año: {@code type-year-%06d} (por ejemplo {@code COT-2026-000001}).
     *
     * @param year año (hora argentina) de la creación de la cotización o de la emisión de la póliza
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public String next(SequenceType type, int year) {
        jdbcTemplate.update("""
                INSERT INTO number_sequences (sequence_type, year, last_value)
                VALUES (?, ?, 0)
                ON CONFLICT (sequence_type, year) DO NOTHING
                """, type.name(), year);
        Integer lastValue = jdbcTemplate.queryForObject("""
                SELECT last_value FROM number_sequences
                WHERE sequence_type = ? AND year = ?
                FOR UPDATE
                """, Integer.class, type.name(), year);
        jdbcTemplate.update("""
                UPDATE number_sequences SET last_value = last_value + 1
                WHERE sequence_type = ? AND year = ?
                """, type.name(), year);
        return String.format(Locale.ROOT, "%s-%d-%06d", type.name(), year, lastValue + 1);
    }
}
