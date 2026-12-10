package ar.com.aseguradora.cotizador.auth;

/** Objeto {@code producer} del login y de {@code /api/auth/me} (02-api §3). */
public record ProducerResponse(Long id, String fullName, String email, String licenseNumber) {

    static ProducerResponse from(Producer producer) {
        return new ProducerResponse(producer.getId(), producer.getFullName(), producer.getEmail(),
                producer.getLicenseNumber());
    }
}
