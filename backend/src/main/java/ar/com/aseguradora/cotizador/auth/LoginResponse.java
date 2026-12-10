package ar.com.aseguradora.cotizador.auth;

import java.time.OffsetDateTime;

/** Respuesta 200 de {@code POST /api/auth/login} (02-api §3). */
public record LoginResponse(String token, OffsetDateTime expiresAt, ProducerResponse producer) {

    /** No expone el token (nunca se loguea). */
    @Override
    public String toString() {
        return "LoginResponse[token=***, expiresAt=" + expiresAt + ", producer=" + producer + "]";
    }
}
