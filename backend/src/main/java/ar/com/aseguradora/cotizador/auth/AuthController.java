package ar.com.aseguradora.cotizador.auth;

import ar.com.aseguradora.cotizador.security.CurrentProducer;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Autenticación (02-api §3). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentProducer currentProducer;

    public AuthController(AuthService authService, CurrentProducer currentProducer) {
        this.authService = authService;
        this.currentProducer = currentProducer;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public ProducerResponse me() {
        return authService.me(currentProducer.id());
    }
}
