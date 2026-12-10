package ar.com.aseguradora.cotizador.quote;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cotizaciones (02-api §6). */
@RestController
@RequestMapping("/api/quotes")
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    /** Cotizar: {@code 200 QuoteCalculation}. Calcula sin guardar ni consumir números (02-api §6.3). */
    @PostMapping("/calculate")
    public QuoteCalculationResponse calculate(@RequestBody QuoteInput input) {
        return quoteService.calculate(input);
    }
}
