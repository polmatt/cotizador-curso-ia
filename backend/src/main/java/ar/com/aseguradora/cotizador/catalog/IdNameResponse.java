package ar.com.aseguradora.cotizador.catalog;

/** Elemento de catálogo con id: {@code { id, name }} (02-api §5, marcas, modelos y versiones). */
public record IdNameResponse(Long id, String name) {

    static IdNameResponse from(Brand brand) {
        return new IdNameResponse(brand.getId(), brand.getName());
    }

    static IdNameResponse from(VehicleModel model) {
        return new IdNameResponse(model.getId(), model.getName());
    }

    static IdNameResponse from(VehicleVersion version) {
        return new IdNameResponse(version.getId(), version.getName());
    }
}
