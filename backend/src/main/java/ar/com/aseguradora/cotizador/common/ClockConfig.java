package ar.com.aseguradora.cotizador.common;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Reloj del sistema en hora argentina (03-backend §3.1). */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Bean
    Clock clock() {
        return Clock.system(ZONE);
    }
}
