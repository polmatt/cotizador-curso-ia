package ar.com.aseguradora.cotizador.pricing;

import ar.com.aseguradora.cotizador.catalog.CodeNameResponse;
import ar.com.aseguradora.cotizador.catalog.IdNameResponse;
import ar.com.aseguradora.cotizador.catalog.Plan;
import ar.com.aseguradora.cotizador.catalog.PlanRepository;
import ar.com.aseguradora.cotizador.catalog.UsageType;
import ar.com.aseguradora.cotizador.catalog.UsageTypeRepository;
import ar.com.aseguradora.cotizador.catalog.VehicleModel;
import ar.com.aseguradora.cotizador.catalog.VehicleType;
import ar.com.aseguradora.cotizador.catalog.VehicleValuation;
import ar.com.aseguradora.cotizador.catalog.VehicleValuationRepository;
import ar.com.aseguradora.cotizador.catalog.VehicleVersion;
import ar.com.aseguradora.cotizador.catalog.VehicleVersionRepository;
import ar.com.aseguradora.cotizador.common.ApiError;
import ar.com.aseguradora.cotizador.common.BusinessException;
import ar.com.aseguradora.cotizador.common.BusinessRules;
import ar.com.aseguradora.cotizador.common.ErrorCode;
import ar.com.aseguradora.cotizador.common.FieldErrorCode;
import ar.com.aseguradora.cotizador.common.MoneyFormatter;
import ar.com.aseguradora.cotizador.customer.Customer;
import ar.com.aseguradora.cotizador.customer.CustomerResponse;
import ar.com.aseguradora.cotizador.customer.CustomerService;
import ar.com.aseguradora.cotizador.customer.DocumentType;
import ar.com.aseguradora.cotizador.customer.DocumentValidator;
import ar.com.aseguradora.cotizador.quote.QuoteInput;
import ar.com.aseguradora.cotizador.tariff.TariffFactors;
import ar.com.aseguradora.cotizador.tariff.TariffService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Valida un {@link QuoteInput} y calcula la cotización (03-backend §5.3, 02-api §6.1). Lo usan Cotizar y Guardar.
 * No guarda nada.
 *
 * <ol>
 *   <li>Formato: todos los errores de campo juntos en un solo {@code 400 VALIDATION_ERROR}.</li>
 *   <li>Reglas de negocio en el orden de 02-api §6.1; se informa la primera que falla.</li>
 *   <li>Valuación (03 §5.1), factores (03 §5.2, {@link TariffService}) y prima ({@link PremiumCalculator}).</li>
 * </ol>
 */
@Service
@Transactional(readOnly = true)
public class QuoteCalculationService {

    private static final int AMOUNT_SCALE = 2;

    private final CustomerService customerService;
    private final VehicleVersionRepository versions;
    private final VehicleValuationRepository valuations;
    private final UsageTypeRepository usageTypes;
    private final PlanRepository plans;
    private final TariffService tariffService;

    public QuoteCalculationService(CustomerService customerService, VehicleVersionRepository versions,
            VehicleValuationRepository valuations, UsageTypeRepository usageTypes, PlanRepository plans,
            TariffService tariffService) {
        this.customerService = customerService;
        this.versions = versions;
        this.valuations = valuations;
        this.usageTypes = usageTypes;
        this.plans = plans;
        this.tariffService = tariffService;
    }

    /**
     * @param today fecha de cálculo (hora argentina): define la edad del cliente, la antigüedad del vehículo y el
     *              rango de años válidos
     */
    public QuoteCalculationResult calculate(QuoteInput input, LocalDate today) {
        ValidInput valid = validate(input, today);

        // 1. Cliente existente (C1)
        Customer customer = customerService.getByDocument(valid.documentType(), input.documentNumber());

        // 2. Persona física de 18 años o más (C5)
        Integer driverAge = customer.isCompany() ? null : customer.ageAt(today);
        if (driverAge != null && driverAge < BusinessRules.MIN_CUSTOMER_AGE) {
            throw new BusinessException(ErrorCode.CUSTOMER_UNDERAGE);
        }

        // 3. Versión existente, del tipo indicado y disponible para el año (V4)
        int year = input.year();
        VehicleVersion version = versions.findWithModelById(input.versionId())
                .filter(found -> found.getModel().getVehicleType() == valid.vehicleType()
                        && found.getModel().isAvailableFor(year, today.getYear()))
                .orElseThrow(() -> new BusinessException(ErrorCode.VEHICLE_NOT_AVAILABLE));

        // 4. Uso permitido para el tipo (V5)
        if (!valid.usageType().isAllowedFor(valid.vehicleType())) {
            throw new BusinessException(ErrorCode.USAGE_NOT_ALLOWED);
        }

        // 5. Versión con valuación (S6)
        VehicleValuation vehicleValuation = valuations.findById(version.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NO_VALUATION));
        BigDecimal value0km = vehicleValuation.getValue0km().setScale(AMOUNT_SCALE);
        ValuationCalculator.Valuation valuation = ValuationCalculator.calculate(value0km, year, today);

        // 6. Suma asegurada dentro de [mín, máx], extremos incluidos (S5)
        //    Se compara el valor recibido, sin tocar su escala: compareTo es barato aunque el exponente sea enorme
        //    (por ejemplo 1e500000000). Recién dentro del rango se normaliza a 2 decimales.
        if (input.insuredAmount().compareTo(valuation.min()) < 0
                || input.insuredAmount().compareTo(valuation.max()) > 0) {
            throw new BusinessException(ErrorCode.INSURED_AMOUNT_OUT_OF_RANGE,
                    MoneyFormatter.thousands(valuation.min()), MoneyFormatter.thousands(valuation.max()));
        }
        BigDecimal insuredAmount = input.insuredAmount().setScale(AMOUNT_SCALE, RoundingMode.UNNECESSARY);

        // Factores y prima (03-backend §5.2)
        TariffFactors factors = tariffService.factors(valid.plan(), valid.usageType(),
                customer.getLocation().getZoneCode(), valuation.vehicleAge(), driverAge);
        PremiumCalculator.Premium premium = PremiumCalculator.calculate(insuredAmount, factors.planRate(),
                factors.zoneFactor(), factors.usageFactor(), factors.vehicleAgeFactor(), factors.driverAgeFactor(),
                factors.taxRate());

        VehicleModel model = version.getModel();
        QuoteCalculationResult.Vehicle vehicle = new QuoteCalculationResult.Vehicle(
                valid.vehicleType(),
                year,
                valuation.vehicleAge(),
                new IdNameResponse(model.getBrand().getId(), model.getBrand().getName()),
                new IdNameResponse(model.getId(), model.getName()),
                new IdNameResponse(version.getId(), version.getName()),
                new CodeNameResponse(valid.usageType().getCode(), valid.usageType().getName()),
                DocumentValidator.normalizePlate(input.plate()));
        Plan plan = valid.plan();
        return new QuoteCalculationResult(
                CustomerResponse.from(customer, today),
                vehicle,
                new QuoteCalculationResult.PlanSummary(plan.getCode(), plan.getName(), plan.getDescription()),
                new QuoteCalculationResult.Valuation(value0km, valuation.suggested(), valuation.min(),
                        valuation.max()),
                insuredAmount,
                factors,
                premium);
    }

    /** Datos ya validados en formato, con los códigos convertidos y los catálogos leídos. */
    private record ValidInput(DocumentType documentType, VehicleType vehicleType, UsageType usageType, Plan plan) {
    }

    /**
     * Validación de formato (02-api §6.1 y §2.2). Si un campo es {@code REQUIRED}, ese es su único error. Junta
     * todos los errores y, si hay alguno, lanza un {@code VALIDATION_ERROR}.
     */
    private ValidInput validate(QuoteInput input, LocalDate today) {
        List<ApiError.FieldError> errors = new ArrayList<>();

        DocumentType documentType = null;
        if (isBlank(input.documentType())) {
            errors.add(required("documentType"));
        } else if (Arrays.stream(DocumentType.values()).noneMatch(type -> type.name().equals(input.documentType()))) {
            errors.add(invalidValue("documentType"));
        } else {
            documentType = DocumentType.valueOf(input.documentType());
        }

        if (isBlank(input.documentNumber())) {
            errors.add(required("documentNumber"));
        } else if (documentType != null && !isValidDocument(documentType, input.documentNumber())) {
            errors.add(ApiError.FieldError.of("documentNumber", FieldErrorCode.INVALID_DOCUMENT));
        }

        VehicleType vehicleType = null;
        if (isBlank(input.vehicleType())) {
            errors.add(required("vehicleType"));
        } else if (Arrays.stream(VehicleType.values()).noneMatch(type -> type.code().equals(input.vehicleType()))) {
            errors.add(invalidValue("vehicleType"));
        } else {
            vehicleType = VehicleType.valueOf(input.vehicleType());
        }

        if (input.year() == null) {
            errors.add(required("year"));
        } else if (input.year() < BusinessRules.MIN_VEHICLE_YEAR || input.year() > today.getYear()) {
            errors.add(invalidValue("year"));
        }

        if (input.versionId() == null) {
            errors.add(required("versionId"));
        }

        UsageType usageType = null;
        if (isBlank(input.usageType())) {
            errors.add(required("usageType"));
        } else {
            usageType = usageTypes.findById(input.usageType()).orElse(null);
            if (usageType == null) {
                errors.add(invalidValue("usageType"));
            }
        }

        if (isBlank(input.plate())) {
            errors.add(required("plate"));
        } else if (!DocumentValidator.isValidPlate(input.plate())) {
            errors.add(ApiError.FieldError.of("plate", FieldErrorCode.INVALID_PLATE));
        }

        Plan plan = null;
        if (isBlank(input.planCode())) {
            errors.add(required("planCode"));
        } else {
            plan = plans.findById(input.planCode()).orElse(null);
            if (plan == null) {
                errors.add(invalidValue("planCode"));
            }
        }

        if (input.insuredAmount() == null) {
            errors.add(required("insuredAmount"));
        } else if (input.insuredAmount().signum() <= 0 || hasMoreThanTwoDecimals(input.insuredAmount())) {
            errors.add(invalidValue("insuredAmount"));
        }

        if (!errors.isEmpty()) {
            throw BusinessException.validation(errors);
        }
        return new ValidInput(documentType, vehicleType, usageType, plan);
    }

    private static boolean isValidDocument(DocumentType documentType, String number) {
        return switch (documentType) {
            case DNI -> DocumentValidator.isValidDni(number);
            case CUIT -> DocumentValidator.isValidCuit(number);
        };
    }

    /**
     * Más de 2 decimales (P10). Solo opera sobre el unscaled value (sin {@code setScale}): no depende del tamaño del
     * exponente. {@code 10.100} tiene 2 decimales; {@code 1e-500000000}, más de 2.
     */
    private static boolean hasMoreThanTwoDecimals(BigDecimal amount) {
        return amount.scale() > AMOUNT_SCALE && amount.stripTrailingZeros().scale() > AMOUNT_SCALE;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static ApiError.FieldError required(String field) {
        return ApiError.FieldError.of(field, FieldErrorCode.REQUIRED);
    }

    private static ApiError.FieldError invalidValue(String field) {
        return ApiError.FieldError.of(field, FieldErrorCode.INVALID_VALUE);
    }
}
