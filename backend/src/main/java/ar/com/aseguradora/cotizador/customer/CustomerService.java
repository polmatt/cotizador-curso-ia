package ar.com.aseguradora.cotizador.customer;

import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Búsqueda de clientes por documento (02-api §4, reglas C1–C4, 03-backend §4.1–4.2). */
@Service
public class CustomerService {

    private final CustomerRepository customers;
    private final Clock clock;

    public CustomerService(CustomerRepository customers, Clock clock) {
        this.customers = customers;
        this.clock = clock;
    }

    /** {@code GET /api/customers}: el cliente con la edad calculada a hoy. */
    @Transactional(readOnly = true)
    public CustomerResponse find(DocumentType documentType, String documentNumber) {
        return CustomerResponse.from(getByDocument(documentType, documentNumber), LocalDate.now(clock));
    }

    /**
     * Valida el formato del documento (C3, C4), normaliza el CUIT y busca el cliente (C1).
     * Formato inválido: {@code INVALID_DOCUMENT}. Formato válido pero no existe: {@code CUSTOMER_NOT_FOUND}.
     */
    @Transactional(readOnly = true)
    public Customer getByDocument(DocumentType documentType, String documentNumber) {
        String normalized = switch (documentType) {
            case DNI -> {
                if (!DocumentValidator.isValidDni(documentNumber)) {
                    throw new BusinessException(ErrorCode.INVALID_DOCUMENT);
                }
                yield documentNumber;
            }
            case CUIT -> {
                if (!DocumentValidator.isValidCuit(documentNumber)) {
                    throw new BusinessException(ErrorCode.INVALID_DOCUMENT);
                }
                yield DocumentValidator.normalizeCuit(documentNumber);
            }
        };
        return customers.findByDocumentTypeAndDocumentNumber(documentType, normalized)
                .orElseThrow(() -> new BusinessException(ErrorCode.CUSTOMER_NOT_FOUND));
    }
}
