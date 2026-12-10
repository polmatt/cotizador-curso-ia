package ar.com.aseguradora.cotizador.catalog;

/**
 * Tipos de vehículo (regla V1, 01-modelo §3.6 y §3.9). No hay tabla: los códigos son los del CHECK
 * {@code vehicle_type} y los nombres, los de CA-VEH-01. El orden de declaración es el del catálogo (02-api §5).
 */
public enum VehicleType {

    AUTO("Auto"),
    MOTO("Moto"),
    CAMIONETA("Camioneta"),
    CAMION("Camión");

    /** Códigos válidos, exactos (en mayúsculas), para validar parámetros y DTOs de entrada. */
    public static final String CODE_PATTERN = "AUTO|MOTO|CAMIONETA|CAMION";

    private final String displayName;

    VehicleType(String displayName) {
        this.displayName = displayName;
    }

    public String code() {
        return name();
    }

    public String displayName() {
        return displayName;
    }
}
