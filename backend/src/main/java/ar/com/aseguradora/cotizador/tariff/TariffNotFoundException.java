package ar.com.aseguradora.cotizador.tariff;

/**
 * Falta una tarifa en la base (error de datos, no de usuario). No es una {@code BusinessException}: termina en
 * {@code 500 INTERNAL_ERROR} y el detalle queda en el log (03-backend §5.2 y §8).
 */
public class TariffNotFoundException extends RuntimeException {

    public TariffNotFoundException(String detail) {
        super(detail);
    }
}
