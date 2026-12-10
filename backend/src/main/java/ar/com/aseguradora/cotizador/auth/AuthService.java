package ar.com.aseguradora.cotizador.auth;

import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.ClockConfig;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import ar.com.aseguradora.cotizador.security.JwtService;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login y productor de la sesión (02-api §3, 03-backend §6.1, manual 5.1). */
@Service
@Transactional(readOnly = true)
public class AuthService {

    private final ProducerRepository producers;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Hash BCrypt de relleno: si el email no existe se compara contra este hash, para que la respuesta
     * tarde lo mismo que con una contraseña incorrecta (03-backend §6.1).
     */
    private final String dummyPasswordHash;

    public AuthService(ProducerRepository producers, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.producers = producers;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /** El email no distingue mayúsculas de minúsculas. Email inexistente o contraseña incorrecta: {@code INVALID_CREDENTIALS}. */
    public LoginResponse login(LoginRequest request) {
        Optional<Producer> producer = producers.findByEmail(request.email().toLowerCase(Locale.ROOT));
        String hash = producer.map(Producer::getPasswordHash).orElse(dummyPasswordHash);
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (producer.isEmpty() || !matches) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        Producer found = producer.get();
        JwtService.IssuedToken issued = jwtService.issue(found.getId(), found.getEmail(), found.getFullName());
        return new LoginResponse(issued.token(), issued.expiresAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                ProducerResponse.from(found));
    }

    /** Productor del token, leído de la base. Si ya no existe: {@code UNAUTHENTICATED}. */
    public ProducerResponse me(long producerId) {
        return producers.findById(producerId)
                .map(ProducerResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED));
    }
}
