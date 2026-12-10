package ar.com.aseguradora.cotizador.catalog;

import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.BusinessRules;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import ar.com.aseguradora.cotizador.pricing.ValuationCalculator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogos (02-api §5, reglas V1, V3, V4, V5, P1, P2) y valuación (03-backend §5.1, reglas S1–S6). */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private static final int AMOUNT_SCALE = 2;

    private final BrandRepository brands;
    private final VehicleModelRepository models;
    private final VehicleVersionRepository versions;
    private final VehicleValuationRepository valuations;
    private final UsageTypeRepository usageTypes;
    private final PlanRepository plans;
    private final Clock clock;

    public CatalogService(BrandRepository brands, VehicleModelRepository models, VehicleVersionRepository versions,
            VehicleValuationRepository valuations, UsageTypeRepository usageTypes, PlanRepository plans, Clock clock) {
        this.brands = brands;
        this.models = models;
        this.versions = versions;
        this.valuations = valuations;
        this.usageTypes = usageTypes;
        this.plans = plans;
        this.clock = clock;
    }

    /** V1: AUTO, MOTO, CAMIONETA, CAMION. */
    public List<CodeNameResponse> vehicleTypes() {
        return Arrays.stream(VehicleType.values()).map(CodeNameResponse::from).toList();
    }

    /** V3 (03-backend §4.3): del año actual a 2010, descendente. */
    public List<Integer> years() {
        return IntStream.iterate(currentYear(), year -> year >= BusinessRules.MIN_VEHICLE_YEAR, year -> year - 1)
                .boxed()
                .toList();
    }

    /** V4: marcas con al menos un modelo del tipo disponible ese año. Año fuera de rango: {@code []}. */
    public List<IdNameResponse> brands(VehicleType vehicleType, int year) {
        if (!isYearInRange(year)) {
            return List.of();
        }
        return brands.findWithModelsAvailable(vehicleType, (short) year).stream()
                .map(IdNameResponse::from)
                .toList();
    }

    /** V4: modelos de la marca y el tipo disponibles ese año. Año fuera de rango: {@code []}. */
    public List<IdNameResponse> models(VehicleType vehicleType, int year, long brandId) {
        if (!isYearInRange(year)) {
            return List.of();
        }
        return models.findByBrandIdAndVehicleTypeAndAvailableFromYearLessThanEqualOrderByNameAsc(
                        brandId, vehicleType, (short) year).stream()
                .map(IdNameResponse::from)
                .toList();
    }

    /** V4: versiones del modelo por {@code display_order}. */
    public List<IdNameResponse> versions(long modelId) {
        return versions.findByModelIdOrderByDisplayOrderAsc(modelId).stream()
                .map(IdNameResponse::from)
                .toList();
    }

    /** V5: usos permitidos para el tipo, por {@code display_order}. */
    public List<CodeNameResponse> usageTypes(VehicleType vehicleType) {
        return usageTypes.findAllowedFor(vehicleType).stream()
                .map(CodeNameResponse::from)
                .toList();
    }

    /** P1, P2: todos los planes, sin filtrar por tipo de vehículo. */
    public List<PlanResponse> plans() {
        return plans.findAllByOrderByDisplayOrderAsc().stream()
                .map(PlanResponse::from)
                .toList();
    }

    /**
     * S1–S4: suma sugerida y rango. Primero la disponibilidad (V4): si la versión no existe o su modelo no está
     * disponible ese año, {@code VEHICLE_NOT_AVAILABLE}. Después la valuación: si no tiene, {@code NO_VALUATION} (S6).
     */
    public ValuationResponse valuation(long versionId, int year) {
        LocalDate today = LocalDate.now(clock);
        VehicleVersion version = versions.findWithModelById(versionId)
                .filter(found -> year >= BusinessRules.MIN_VEHICLE_YEAR
                        && found.getModel().isAvailableFor(year, today.getYear()))
                .orElseThrow(() -> new BusinessException(ErrorCode.VEHICLE_NOT_AVAILABLE));
        VehicleValuation valuation = valuations.findById(version.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NO_VALUATION));

        BigDecimal value0km = valuation.getValue0km().setScale(AMOUNT_SCALE);
        ValuationCalculator.Valuation result = ValuationCalculator.calculate(value0km, year, today);
        return new ValuationResponse(version.getId(), year, result.vehicleAge(), value0km,
                result.suggested(), result.min(), result.max());
    }

    private boolean isYearInRange(int year) {
        return year >= BusinessRules.MIN_VEHICLE_YEAR && year <= currentYear();
    }

    private int currentYear() {
        return LocalDate.now(clock).getYear();
    }
}
