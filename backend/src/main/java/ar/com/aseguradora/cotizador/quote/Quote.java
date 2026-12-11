package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.catalog.Plan;
import ar.com.aseguradora.cotizador.catalog.UsageType;
import ar.com.aseguradora.cotizador.catalog.VehicleType;
import ar.com.aseguradora.cotizador.catalog.VehicleVersion;
import ar.com.aseguradora.cotizador.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Cotización guardada (01-modelo §3.10). Guarda los datos de entrada y <strong>todos</strong> los valores usados en
 * el cálculo (snapshot, Q2, D5): nunca se recalcula con las tarifas vigentes. Solo cambia {@code status} (Q4): al
 * consultar, con sentencias {@code UPDATE} (03-backend §7.3); al emitir, con la fila bloqueada (03-backend §7.4).
 */
@Entity
@Table(name = "quotes")
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "number", nullable = false, length = 15, updatable = false)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 12)
    private QuoteStatus status;

    /** Productor que la creó (Q6). */
    @Column(name = "producer_id", nullable = false, updatable = false)
    private Long producerId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, updatable = false)
    private Customer customer;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "quote_date", nullable = false, updatable = false)
    private LocalDate quoteDate;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private LocalDate expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 10, updatable = false)
    private VehicleType vehicleType;

    @Column(name = "vehicle_year", nullable = false, updatable = false)
    private Short vehicleYear;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false, updatable = false)
    private VehicleVersion version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usage_type_code", nullable = false, updatable = false)
    private UsageType usageType;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "plate", nullable = false, length = 6, updatable = false)
    private String plate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_code", nullable = false, updatable = false)
    private Plan plan;

    @Column(name = "value_0km", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal value0km;

    @Column(name = "vehicle_age", nullable = false, updatable = false)
    private Short vehicleAge;

    @Column(name = "suggested_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal suggestedAmount;

    @Column(name = "min_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal minAmount;

    @Column(name = "max_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal maxAmount;

    @Column(name = "insured_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal insuredAmount;

    @Column(name = "plan_rate", nullable = false, precision = 7, scale = 4, updatable = false)
    private BigDecimal planRate;

    /** Snapshot, sin FK: es histórico. */
    @Column(name = "zone_code", nullable = false, length = 10, updatable = false)
    private String zoneCode;

    @Column(name = "zone_factor", nullable = false, precision = 7, scale = 4, updatable = false)
    private BigDecimal zoneFactor;

    @Column(name = "usage_factor", nullable = false, precision = 7, scale = 4, updatable = false)
    private BigDecimal usageFactor;

    @Column(name = "vehicle_age_factor", nullable = false, precision = 7, scale = 4, updatable = false)
    private BigDecimal vehicleAgeFactor;

    /** {@code null} para empresas. */
    @Column(name = "driver_age", updatable = false)
    private Short driverAge;

    @Column(name = "driver_age_factor", nullable = false, precision = 7, scale = 4, updatable = false)
    private BigDecimal driverAgeFactor;

    @Column(name = "monthly_premium", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal monthlyPremium;

    @Column(name = "tax_rate", nullable = false, precision = 7, scale = 4, updatable = false)
    private BigDecimal taxRate;

    @Column(name = "tax_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal taxAmount;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2, updatable = false)
    private BigDecimal totalAmount;

    protected Quote() {
    }

    /** Datos de entrada y snapshot del cálculo. */
    record Snapshot(
            VehicleType vehicleType,
            int vehicleYear,
            String plate,
            BigDecimal value0km,
            int vehicleAge,
            BigDecimal suggestedAmount,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            BigDecimal insuredAmount,
            BigDecimal planRate,
            String zoneCode,
            BigDecimal zoneFactor,
            BigDecimal usageFactor,
            BigDecimal vehicleAgeFactor,
            Integer driverAge,
            BigDecimal driverAgeFactor,
            BigDecimal monthlyPremium,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal totalAmount) {
    }

    /** Nueva cotización en estado {@code CALCULATED} (03-backend §7.1). */
    static Quote calculated(String number, long producerId, Customer customer, VehicleVersion version,
            UsageType usageType, Plan plan, Instant createdAt, LocalDate quoteDate, LocalDate expiresAt,
            Snapshot snapshot) {
        Quote quote = new Quote();
        quote.number = number;
        quote.status = QuoteStatus.CALCULATED;
        quote.producerId = producerId;
        quote.customer = customer;
        quote.version = version;
        quote.usageType = usageType;
        quote.plan = plan;
        quote.createdAt = createdAt;
        quote.quoteDate = quoteDate;
        quote.expiresAt = expiresAt;
        quote.vehicleType = snapshot.vehicleType();
        quote.vehicleYear = (short) snapshot.vehicleYear();
        quote.plate = snapshot.plate();
        quote.value0km = snapshot.value0km();
        quote.vehicleAge = (short) snapshot.vehicleAge();
        quote.suggestedAmount = snapshot.suggestedAmount();
        quote.minAmount = snapshot.minAmount();
        quote.maxAmount = snapshot.maxAmount();
        quote.insuredAmount = snapshot.insuredAmount();
        quote.planRate = snapshot.planRate();
        quote.zoneCode = snapshot.zoneCode();
        quote.zoneFactor = snapshot.zoneFactor();
        quote.usageFactor = snapshot.usageFactor();
        quote.vehicleAgeFactor = snapshot.vehicleAgeFactor();
        quote.driverAge = snapshot.driverAge() == null ? null : snapshot.driverAge().shortValue();
        quote.driverAgeFactor = snapshot.driverAgeFactor();
        quote.monthlyPremium = snapshot.monthlyPremium();
        quote.taxRate = snapshot.taxRate();
        quote.taxAmount = snapshot.taxAmount();
        quote.totalAmount = snapshot.totalAmount();
        return quote;
    }

    /**
     * Paso a vencida al intentar emitirla después de {@code expires_at} (03-backend §7.4 paso 3, manual 8.1). Solo
     * cambia una cotización {@code CALCULATED}: una emitida nunca vence.
     */
    public void markExpired() {
        if (status != QuoteStatus.CALCULATED) {
            throw new IllegalStateException("Solo vence una cotización CALCULATED: " + number + " está " + status);
        }
        status = QuoteStatus.EXPIRED;
    }

    /** Pasa a {@code EMITTED} al emitir su póliza (03-backend §7.4 paso 7, E8). Solo desde {@code CALCULATED} (E1). */
    public void markEmitted() {
        if (status != QuoteStatus.CALCULATED) {
            throw new IllegalStateException("Solo se emite una cotización CALCULATED: " + number + " está " + status);
        }
        status = QuoteStatus.EMITTED;
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public QuoteStatus getStatus() {
        return status;
    }

    public Long getProducerId() {
        return producerId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public LocalDate getQuoteDate() {
        return quoteDate;
    }

    public LocalDate getExpiresAt() {
        return expiresAt;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public int getVehicleYear() {
        return vehicleYear;
    }

    public VehicleVersion getVersion() {
        return version;
    }

    public UsageType getUsageType() {
        return usageType;
    }

    public String getPlate() {
        return plate;
    }

    public Plan getPlan() {
        return plan;
    }

    public BigDecimal getValue0km() {
        return value0km;
    }

    public int getVehicleAge() {
        return vehicleAge;
    }

    public BigDecimal getSuggestedAmount() {
        return suggestedAmount;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public BigDecimal getInsuredAmount() {
        return insuredAmount;
    }

    public BigDecimal getPlanRate() {
        return planRate;
    }

    public String getZoneCode() {
        return zoneCode;
    }

    public BigDecimal getZoneFactor() {
        return zoneFactor;
    }

    public BigDecimal getUsageFactor() {
        return usageFactor;
    }

    public BigDecimal getVehicleAgeFactor() {
        return vehicleAgeFactor;
    }

    public Integer getDriverAge() {
        return driverAge == null ? null : driverAge.intValue();
    }

    public BigDecimal getDriverAgeFactor() {
        return driverAgeFactor;
    }

    public BigDecimal getMonthlyPremium() {
        return monthlyPremium;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}
