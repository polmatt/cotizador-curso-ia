package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.pricing.QuoteCalculationService;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de cotizaciones (02-api §6, 03-backend §7). */
@Service
public class QuoteService {

    private final QuoteCalculationService calculationService;
    private final Clock clock;

    public QuoteService(QuoteCalculationService calculationService, Clock clock) {
        this.calculationService = calculationService;
        this.clock = clock;
    }

    /** Cotizar (02-api §6.3, manual 5.2): calcula con las tarifas vigentes, a la fecha de hoy, sin guardar nada. */
    @Transactional(readOnly = true)
    public QuoteCalculationResponse calculate(QuoteInput input) {
        return QuoteCalculationResponse.from(calculationService.calculate(input, LocalDate.now(clock)));
    }
}
