package ar.com.aseguradora.cotizador.customer;

import java.time.LocalDate;

/**
 * Cliente tal como lo devuelve la API (02-api §4). Se reutiliza en cotizaciones y pólizas.
 * Los campos que no aplican al tipo de cliente van en {@code null} (no se omiten).
 */
public record CustomerResponse(
        Long id,
        DocumentType documentType,
        String documentNumber,
        CustomerType customerType,
        String firstName,
        String lastName,
        String businessName,
        LocalDate birthDate,
        Integer age,
        String email,
        String phone,
        String address,
        String postalCode,
        LocationResponse location) {

    /** {@code age} se calcula a la fecha {@code today} (03-backend §4.2). */
    public static CustomerResponse from(Customer customer, LocalDate today) {
        return new CustomerResponse(
                customer.getId(),
                customer.getDocumentType(),
                customer.getDocumentNumber(),
                customer.getCustomerType(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getBusinessName(),
                customer.getBirthDate(),
                customer.ageAt(today),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress(),
                customer.getPostalCode(),
                LocationResponse.from(customer.getLocation()));
    }
}
