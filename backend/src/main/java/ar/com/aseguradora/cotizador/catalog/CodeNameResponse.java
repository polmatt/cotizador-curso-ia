package ar.com.aseguradora.cotizador.catalog;

/** Elemento de catálogo con código: {@code { code, name }} (02-api §5, tipos de vehículo y usos). */
public record CodeNameResponse(String code, String name) {

    static CodeNameResponse from(VehicleType vehicleType) {
        return new CodeNameResponse(vehicleType.code(), vehicleType.displayName());
    }

    static CodeNameResponse from(UsageType usageType) {
        return new CodeNameResponse(usageType.getCode(), usageType.getName());
    }
}
