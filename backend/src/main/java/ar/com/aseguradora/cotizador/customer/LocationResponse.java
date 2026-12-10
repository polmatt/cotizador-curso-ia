package ar.com.aseguradora.cotizador.customer;

/** Objeto {@code location} de {@code CustomerResponse} (02-api §4). */
public record LocationResponse(Long id, String name, String province, String zoneCode) {

    static LocationResponse from(Location location) {
        return new LocationResponse(location.getId(), location.getName(), location.getProvince(),
                location.getZoneCode());
    }
}
