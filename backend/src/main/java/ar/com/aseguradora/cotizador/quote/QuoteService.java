package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.catalog.PlanRepository;
import ar.com.aseguradora.cotizador.catalog.UsageTypeRepository;
import ar.com.aseguradora.cotizador.catalog.VehicleVersionRepository;
import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.BusinessRules;
import ar.com.aseguradora.cotizador.common.ClockConfig;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import ar.com.aseguradora.cotizador.customer.CustomerRepository;
import ar.com.aseguradora.cotizador.numbering.NumberSequenceService;
import ar.com.aseguradora.cotizador.numbering.SequenceType;
import ar.com.aseguradora.cotizador.policy.PolicyRepository;
import ar.com.aseguradora.cotizador.pricing.PremiumCalculator;
import ar.com.aseguradora.cotizador.pricing.QuoteCalculationResult;
import ar.com.aseguradora.cotizador.pricing.QuoteCalculationService;
import ar.com.aseguradora.cotizador.tariff.TariffFactors;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de cotizaciones (02-api §6, 03-backend §7). */
@Service
public class QuoteService {

    private final QuoteCalculationService calculationService;
    private final NumberSequenceService numberSequenceService;
    private final QuoteRepository quotes;
    private final CustomerRepository customers;
    private final VehicleVersionRepository versions;
    private final UsageTypeRepository usageTypes;
    private final PlanRepository plans;
    private final PolicyRepository policies;
    private final Clock clock;

    public QuoteService(QuoteCalculationService calculationService, NumberSequenceService numberSequenceService,
            QuoteRepository quotes, CustomerRepository customers, VehicleVersionRepository versions,
            UsageTypeRepository usageTypes, PlanRepository plans, PolicyRepository policies, Clock clock) {
        this.calculationService = calculationService;
        this.numberSequenceService = numberSequenceService;
        this.quotes = quotes;
        this.customers = customers;
        this.versions = versions;
        this.usageTypes = usageTypes;
        this.plans = plans;
        this.policies = policies;
        this.clock = clock;
    }

    /** Cotizar (02-api §6.3, manual 5.2): calcula con las tarifas vigentes, a la fecha de hoy, sin guardar nada. */
    @Transactional(readOnly = true)
    public QuoteCalculationResponse calculate(QuoteInput input) {
        return QuoteCalculationResponse.from(calculationService.calculate(input, LocalDate.now(clock)));
    }

    /**
     * Guardar cotización (03-backend §7.1, Q1–Q7): vuelve a validar y calcular con las tarifas vigentes (D9). Si el
     * cálculo falla, no se guarda nada ni se consume un número. El número usa el año de hoy (hora argentina).
     */
    @Transactional
    public QuoteDetailResponse create(QuoteInput input, long producerId) {
        // Un solo instante, truncado a segundos (formato de 02-api §1): lo guardado, el POST y el GET coinciden.
        // quote_date es la fecha (hora argentina) de ese mismo instante (01-modelo §3.10).
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        LocalDate quoteDate = LocalDate.ofInstant(now, ClockConfig.ZONE);

        QuoteCalculationResult result = calculationService.calculate(input, quoteDate);
        String number = numberSequenceService.next(SequenceType.COT, quoteDate.getYear());

        QuoteCalculationResult.Vehicle vehicle = result.vehicle();
        TariffFactors factors = result.factors();
        PremiumCalculator.Premium premium = result.premium();
        Quote.Snapshot snapshot = new Quote.Snapshot(
                vehicle.vehicleType(),
                vehicle.year(),
                vehicle.plate(),
                result.valuation().value0km(),
                vehicle.vehicleAge(),
                result.valuation().suggestedAmount(),
                result.valuation().minAmount(),
                result.valuation().maxAmount(),
                result.insuredAmount(),
                factors.planRate(),
                factors.zoneCode(),
                factors.zoneFactor(),
                factors.usageFactor(),
                factors.vehicleAgeFactor(),
                factors.driverAge(),
                factors.driverAgeFactor(),
                premium.monthlyPremium(),
                factors.taxRate(),
                premium.taxAmount(),
                premium.totalAmount());
        Quote quote = Quote.calculated(
                number,
                producerId,
                customers.getReferenceById(result.customer().id()),
                versions.getReferenceById(vehicle.version().id()),
                usageTypes.getReferenceById(vehicle.usageType().code()),
                plans.getReferenceById(result.plan().code()),
                now,
                quoteDate,
                quoteDate.plusDays(BusinessRules.QUOTE_VALIDITY_DAYS),
                snapshot);
        quotes.save(quote);
        return QuoteMapper.toDetail(quote, null, quoteDate);
    }

    /**
     * Mis cotizaciones (02-api §6.6, Q5): antes de leer, pasa a {@code EXPIRED} y guarda las vencidas del productor
     * (03-backend §7.3, D12). Por eso no es {@code readOnly}.
     */
    @Transactional
    public List<QuoteSummaryResponse> list(long producerId) {
        quotes.expireOverdue(producerId, LocalDate.now(clock));
        return quotes.findAllForList(producerId).stream()
                .map(QuoteMapper::toSummary)
                .toList();
    }

    /**
     * Detalle (02-api §6.7): si está vencida, primero la pasa a {@code EXPIRED} y lo guarda (D12). Inexistente o de
     * otro productor: {@code QUOTE_NOT_FOUND}, sin distinguir los casos (Q5).
     */
    @Transactional
    public QuoteDetailResponse get(String number, long producerId) {
        LocalDate today = LocalDate.now(clock);
        quotes.expireOverdue(producerId, number, today);
        Quote quote = quotes.findByNumberAndProducerId(number, producerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUOTE_NOT_FOUND));
        // policyNumber solo si está EMITTED (02-api §6.5).
        String policyNumber = quote.getStatus() == QuoteStatus.EMITTED
                ? policies.findNumberByQuoteNumberAndProducerId(number, producerId).orElse(null)
                : null;
        return QuoteMapper.toDetail(quote, policyNumber, today);
    }
}
