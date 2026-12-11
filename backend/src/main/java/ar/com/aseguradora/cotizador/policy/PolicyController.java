package ar.com.aseguradora.cotizador.policy;

import ar.com.aseguradora.cotizador.security.CurrentProducer;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Pólizas (02-api §7). Sin {@code PUT}, {@code PATCH} ni {@code DELETE} (02-api §1): responden 405. */
@RestController
public class PolicyController {

    private final PolicyService policyService;
    private final CurrentProducer currentProducer;

    public PolicyController(PolicyService policyService, CurrentProducer currentProducer) {
        this.policyService = policyService;
        this.currentProducer = currentProducer;
    }

    /**
     * Emitir: {@code 201 PolicyDetail} con {@code Location: /api/policies/{number}} (02-api §7.1). Sin cuerpo es lo
     * mismo que sin {@code startDate}.
     */
    @PostMapping("/api/quotes/{number}/policy")
    public ResponseEntity<PolicyDetailResponse> emit(@PathVariable("number") String quoteNumber,
            @RequestBody(required = false) EmitPolicyRequest request) {
        PolicyDetailResponse detail = policyService.emit(quoteNumber, currentProducer.id(),
                request == null ? null : request.startDate());
        return ResponseEntity.created(URI.create("/api/policies/" + detail.number())).body(detail);
    }

    /** Detalle (02-api §7.3). */
    @GetMapping("/api/policies/{number}")
    public PolicyDetailResponse get(@PathVariable("number") String number) {
        return policyService.get(number, currentProducer.id());
    }
}
