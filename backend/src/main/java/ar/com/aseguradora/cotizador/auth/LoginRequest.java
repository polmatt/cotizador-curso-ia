package ar.com.aseguradora.cotizador.auth;

import jakarta.validation.constraints.NotBlank;

/** Request de {@code POST /api/auth/login} (02-api §3). */
public record LoginRequest(@NotBlank String email, @NotBlank String password) {

    /** No expone la contraseña (nunca se loguea). */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
