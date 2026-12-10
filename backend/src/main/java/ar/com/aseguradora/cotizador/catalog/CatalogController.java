package ar.com.aseguradora.cotizador.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catálogos y valuación (02-api §5). Parámetro ausente o vacío: {@code REQUIRED}. {@code vehicleType}
 * distinto de AUTO, MOTO, CAMIONETA o CAMION (exacto) o número mal formado: {@code INVALID_VALUE}.
 * Todos son {@code 400 VALIDATION_ERROR}.
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/catalog/vehicle-types")
    public List<CodeNameResponse> vehicleTypes() {
        return catalogService.vehicleTypes();
    }

    @GetMapping("/catalog/years")
    public List<Integer> years() {
        return catalogService.years();
    }

    @GetMapping("/catalog/brands")
    public List<IdNameResponse> brands(
            @RequestParam(name = "vehicleType", required = false) @NotBlank @Pattern(regexp = VehicleType.CODE_PATTERN)
            String vehicleType,
            @RequestParam(name = "year", required = false) @NotNull Integer year) {
        return catalogService.brands(VehicleType.valueOf(vehicleType), year);
    }

    @GetMapping("/catalog/models")
    public List<IdNameResponse> models(
            @RequestParam(name = "vehicleType", required = false) @NotBlank @Pattern(regexp = VehicleType.CODE_PATTERN)
            String vehicleType,
            @RequestParam(name = "year", required = false) @NotNull Integer year,
            @RequestParam(name = "brandId", required = false) @NotNull Long brandId) {
        return catalogService.models(VehicleType.valueOf(vehicleType), year, brandId);
    }

    @GetMapping("/catalog/versions")
    public List<IdNameResponse> versions(
            @RequestParam(name = "modelId", required = false) @NotNull Long modelId) {
        return catalogService.versions(modelId);
    }

    @GetMapping("/catalog/usage-types")
    public List<CodeNameResponse> usageTypes(
            @RequestParam(name = "vehicleType", required = false) @NotBlank @Pattern(regexp = VehicleType.CODE_PATTERN)
            String vehicleType) {
        return catalogService.usageTypes(VehicleType.valueOf(vehicleType));
    }

    /** Los planes no se filtran por tipo de vehículo (regla P2 del manual): los parámetros se ignoran. */
    @GetMapping("/catalog/plans")
    public List<PlanResponse> plans() {
        return catalogService.plans();
    }

    @GetMapping("/valuations")
    public ValuationResponse valuation(
            @RequestParam(name = "versionId", required = false) @NotNull Long versionId,
            @RequestParam(name = "year", required = false) @NotNull Integer year) {
        return catalogService.valuation(versionId, year);
    }
}
