package ar.com.aseguradora.cotizador.policy;

import ar.com.aseguradora.cotizador.quote.Quote;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Póliza emitida (01-modelo §3.11). No copia condiciones ni precios: los toma de su cotización, que es inmutable
 * (E6). El productor es el de la cotización (E10). Solo cambia {@code status}, con la sentencia {@code UPDATE} de
 * 03-backend §7.3.
 */
@Entity
@Table(name = "policies")
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "number", nullable = false, length = 15, updatable = false)
    private String number;

    /** Como máximo una póliza por cotización (E2): {@code UNIQUE (quote_id)}. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quote_id", nullable = false, updatable = false)
    private Quote quote;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private PolicyStatus status;

    @Column(name = "start_date", nullable = false, updatable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false, updatable = false)
    private LocalDate endDate;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    /** Fecha (hora argentina) de {@code issued_at}; define el año del número (E9). */
    @Column(name = "issue_date", nullable = false, updatable = false)
    private LocalDate issueDate;

    protected Policy() {
    }

    /** Póliza nueva, {@code ACTIVE} desde la emisión aunque empiece en el futuro (E8, 8.2). Vigencia de 1 año (E5). */
    static Policy active(String number, Quote quote, LocalDate startDate, Instant issuedAt, LocalDate issueDate) {
        Policy policy = new Policy();
        policy.number = number;
        policy.quote = quote;
        policy.status = PolicyStatus.ACTIVE;
        policy.startDate = startDate;
        policy.endDate = PolicyTerm.endDate(startDate);
        policy.issuedAt = issuedAt;
        policy.issueDate = issueDate;
        return policy;
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public Quote getQuote() {
        return quote;
    }

    public PolicyStatus getStatus() {
        return status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }
}
