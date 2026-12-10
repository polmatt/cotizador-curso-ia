package ar.com.aseguradora.cotizador.security;

import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Productor autenticado en la petición actual (03-backend §6.2). */
@Component
public class CurrentProducer {

    /** Id del productor, tomado del {@code sub} del JWT. Sin un {@code sub} válido es {@code UNAUTHENTICATED}. */
    public long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        try {
            return Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
    }
}
