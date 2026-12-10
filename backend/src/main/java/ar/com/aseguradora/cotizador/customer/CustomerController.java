package ar.com.aseguradora.cotizador.customer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Clientes (02-api §4). */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * Ausente o vacío: {@code REQUIRED}. {@code documentType} distinto de {@code DNI} o {@code CUIT}
     * (exacto): {@code INVALID_VALUE}. Ambos son {@code 400 VALIDATION_ERROR}.
     */
    @GetMapping
    public CustomerResponse find(
            @RequestParam(name = "documentType", required = false) @NotBlank @Pattern(regexp = "DNI|CUIT")
            String documentType,
            @RequestParam(name = "documentNumber", required = false) @NotBlank
            String documentNumber) {
        return customerService.find(DocumentType.valueOf(documentType), documentNumber);
    }
}
