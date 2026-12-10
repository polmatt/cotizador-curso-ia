package ar.com.aseguradora.cotizador.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del JWT (03-backend §3.2 y §6.1): {@code app.jwt.secret} (mínimo 32 bytes, obligatorio)
 * y {@code app.jwt.expiration} (P13).
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration expiration) {

    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("app.jwt.secret es obligatorio y debe tener al menos 32 bytes");
        }
        if (expiration == null || expiration.isZero() || expiration.isNegative()) {
            throw new IllegalArgumentException("app.jwt.expiration es obligatorio y debe ser positivo");
        }
    }

    /** Clave HMAC para firmar y verificar los tokens (HS256). */
    public SecretKey secretKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** No expone el secreto (nunca se loguea). */
    @Override
    public String toString() {
        return "JwtProperties[secret=***, expiration=" + expiration + "]";
    }
}
