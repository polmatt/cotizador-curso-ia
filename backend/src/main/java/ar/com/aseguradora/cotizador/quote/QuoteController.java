package ar.com.aseguradora.cotizador.quote;

import ar.com.aseguradora.cotizador.security.CurrentProducer;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cotizaciones (02-api §6). Sin {@code PUT}, {@code PATCH} ni {@code DELETE} (Q4): responden 405. */
@RestController
@RequestMapping("/api/quotes")
public class QuoteController {

    private final QuoteService quoteService;
    private final CurrentProducer currentProducer;

    public QuoteController(QuoteService quoteService, CurrentProducer currentProducer) {
        this.quoteService = quoteService;
        this.currentProducer = currentProducer;
    }

    /** Cotizar: {@code 200 QuoteCalculation}. Calcula sin guardar ni consumir números (02-api §6.3). */
    @PostMapping("/calculate")
    public QuoteCalculationResponse calculate(@RequestBody QuoteInput input) {
        return quoteService.calculate(input);
    }

    /** Guardar: {@code 201 QuoteDetail} con {@code Location: /api/quotes/{number}} (02-api §6.4). */
    @PostMapping
    public ResponseEntity<QuoteDetailResponse> create(@RequestBody QuoteInput input) {
        QuoteDetailResponse detail = quoteService.create(input, currentProducer.id());
        return ResponseEntity.created(URI.create("/api/quotes/" + detail.number())).body(detail);
    }

    /** Mis cotizaciones (02-api §6.6). */
    @GetMapping
    public List<QuoteSummaryResponse> list() {
        return quoteService.list(currentProducer.id());
    }

    /** Detalle (02-api §6.7). */
    @GetMapping("/{number}")
    public QuoteDetailResponse get(@PathVariable("number") String number) {
        return quoteService.get(number, currentProducer.id());
    }
}
