package ar.com.aseguradora.cotizador.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Emite los tokens de sesión (03-backend §6.1). Claims: {@code sub} = id del productor, {@code email},
 * {@code name}, {@code iat} = ahora según el {@link Clock} y {@code exp} = {@code iat + app.jwt.expiration}.
 */
@Service
public class JwtService {

    public static final String EMAIL_CLAIM = "email";
    public static final String NAME_CLAIM = "name";

    private final JwtEncoder encoder;
    private final Clock clock;
    private final Duration expiration;

    public JwtService(JwtEncoder encoder, Clock clock, JwtProperties properties) {
        this.encoder = encoder;
        this.clock = clock;
        this.expiration = properties.expiration();
    }

    /**
     * Emite un token para el productor. {@code iat} se trunca a segundos porque los claims de fecha del JWT
     * se expresan en segundos; así {@code expiresAt} coincide con el {@code exp} del token.
     */
    public IssuedToken issue(long producerId, String email, String name) {
        Instant issuedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(expiration);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Long.toString(producerId))
                .claim(EMAIL_CLAIM, email)
                .claim(NAME_CLAIM, name)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, issuedAt, expiresAt);
    }

    /** Token emitido y sus instantes de emisión y vencimiento. */
    public record IssuedToken(String token, Instant issuedAt, Instant expiresAt) {

        /** No expone el token (nunca se loguea). */
        @Override
        public String toString() {
            return "IssuedToken[token=***, issuedAt=" + issuedAt + ", expiresAt=" + expiresAt + "]";
        }
    }
}
