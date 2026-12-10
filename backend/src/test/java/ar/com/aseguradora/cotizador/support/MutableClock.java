package ar.com.aseguradora.cotizador.support;

import ar.com.aseguradora.cotizador.common.ClockConfig;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Reloj fijo que se puede mover, para los tests (03-backend §3.1 y §9). */
public class MutableClock extends Clock {

    /** "Hoy" de los criterios: 20/11/2026 10:00, hora argentina (D14). */
    public static final Instant DEFAULT_INSTANT = OffsetDateTime.parse("2026-11-20T10:00:00-03:00").toInstant();

    private volatile Instant instant = DEFAULT_INSTANT;

    @Override
    public ZoneId getZone() {
        return ClockConfig.ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }

    public void setInstant(Instant instant) {
        this.instant = instant;
    }

    public void setInstant(OffsetDateTime dateTime) {
        this.instant = dateTime.toInstant();
    }

    public void reset() {
        this.instant = DEFAULT_INSTANT;
    }
}
