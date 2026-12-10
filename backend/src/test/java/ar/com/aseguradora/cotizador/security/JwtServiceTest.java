package ar.com.aseguradora.cotizador.security;

import static org.assertj.core.api.Assertions.assertThat;

import ar.com.aseguradora.cotizador.common.ClockConfig;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Etapa 1: claims del token (03-backend §6.1). Unitario, sin Spring. */
class JwtServiceTest {

    private static final JwtProperties PROPERTIES =
            new JwtProperties("test-secret-solo-para-tests-0123456789abcdef", Duration.ofHours(8));

    private static final Instant NOW = OffsetDateTime.parse("2026-11-20T10:00:00.750-03:00").toInstant();

    private final Clock clock = Clock.fixed(NOW, ClockConfig.ZONE);
    private final JwtService jwtService = new JwtService(
            new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(PROPERTIES.secretKey())), clock, PROPERTIES);

    @Test
    @DisplayName("El token lleva sub = id del productor, email, name, iat = ahora (en segundos) y exp = iat + 8 h, firmado HS256")
    void issuesTokenWithExpectedClaims() {
        JwtService.IssuedToken issued = jwtService.issue(1L, "ana.torres@aseguradora.test", "Ana Torres");

        Jwt jwt = decoder().decode(issued.token());

        Instant expectedIat = OffsetDateTime.parse("2026-11-20T10:00:00-03:00").toInstant();
        Instant expectedExp = OffsetDateTime.parse("2026-11-20T18:00:00-03:00").toInstant();
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsString("email")).isEqualTo("ana.torres@aseguradora.test");
        assertThat(jwt.getClaimAsString("name")).isEqualTo("Ana Torres");
        assertThat(jwt.getIssuedAt()).isEqualTo(expectedIat);
        assertThat(jwt.getExpiresAt()).isEqualTo(expectedExp);
        assertThat(issued.issuedAt()).isEqualTo(expectedIat);
        assertThat(issued.expiresAt()).isEqualTo(expectedExp);
    }

    @Test
    @DisplayName("toString del token emitido no expone el token")
    void toStringDoesNotExposeToken() {
        JwtService.IssuedToken issued = jwtService.issue(1L, "ana.torres@aseguradora.test", "Ana Torres");

        assertThat(issued.toString()).doesNotContain(issued.token());
    }

    private NimbusJwtDecoder decoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(PROPERTIES.secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator validator = new JwtTimestampValidator(Duration.ZERO);
        validator.setClock(clock);
        decoder.setJwtValidator(validator);
        return decoder;
    }
}
