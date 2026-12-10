package ar.com.aseguradora.cotizador.tariff;

import ar.com.aseguradora.cotizador.catalog.Plan;
import ar.com.aseguradora.cotizador.catalog.UsageType;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Búsqueda de tasas y factores vigentes (03-backend §5.2). Las tarifas están en la base, nunca en el código.
 * Si falta una, lanza {@link TariffNotFoundException}: {@code 500 INTERNAL_ERROR} con el detalle en el log.
 */
@Service
@Transactional(readOnly = true)
public class TariffService {

    private final ZoneRepository zones;
    private final VehicleAgeFactorRepository vehicleAgeFactors;
    private final DriverAgeFactorRepository driverAgeFactors;
    private final TariffParameterRepository parameters;

    public TariffService(ZoneRepository zones, VehicleAgeFactorRepository vehicleAgeFactors,
            DriverAgeFactorRepository driverAgeFactors, TariffParameterRepository parameters) {
        this.zones = zones;
        this.vehicleAgeFactors = vehicleAgeFactors;
        this.driverAgeFactors = driverAgeFactors;
        this.parameters = parameters;
    }

    /**
     * Todos los factores de un cálculo.
     *
     * @param zoneCode   zona de la localidad del cliente (C7)
     * @param vehicleAge antigüedad del vehículo (manual 7.5)
     * @param driverAge  edad del cliente persona física; {@code null} para empresas (manual 7.6)
     */
    public TariffFactors factors(Plan plan, UsageType usageType, String zoneCode, int vehicleAge, Integer driverAge) {
        return new TariffFactors(
                plan.getMonthlyRate(),
                zoneCode,
                zoneFactor(zoneCode),
                usageType.getFactor(),
                vehicleAgeFactor(vehicleAge),
                driverAge,
                driverAgeFactor(driverAge),
                parameter(TariffParameter.TAX_RATE));
    }

    /** {@code zones.factor} de la zona. */
    public BigDecimal zoneFactor(String zoneCode) {
        return zones.findById(zoneCode)
                .map(Zone::getFactor)
                .orElseThrow(() -> new TariffNotFoundException("No existe la zona " + zoneCode));
    }

    /** Fila de {@code vehicle_age_factors} que contiene la antigüedad. */
    public BigDecimal vehicleAgeFactor(int vehicleAge) {
        AgeFactorTable table = new AgeFactorTable(vehicleAgeFactors.findAll().stream()
                .map(row -> new AgeFactorTable.Bracket(row.getMinAge(), row.getMaxAge(), row.getFactor()))
                .toList());
        return table.factorFor(vehicleAge)
                .orElseThrow(() -> new TariffNotFoundException(
                        "No hay factor de antigüedad para " + vehicleAge + " años"));
    }

    /** Persona: fila de {@code driver_age_factors} que contiene la edad. Empresa: {@code COMPANY_DRIVER_FACTOR}. */
    public BigDecimal driverAgeFactor(Integer driverAge) {
        boolean company = driverAge == null;
        AgeFactorTable table = company
                ? new AgeFactorTable(List.of())
                : new AgeFactorTable(driverAgeFactors.findAll().stream()
                        .map(row -> new AgeFactorTable.Bracket(row.getMinAge(), row.getMaxAge(), row.getFactor()))
                        .toList());
        BigDecimal companyFactor = company ? parameter(TariffParameter.COMPANY_DRIVER_FACTOR) : null;
        return AgeFactorTable.driverFactor(driverAge, table, companyFactor)
                .orElseThrow(() -> new TariffNotFoundException(
                        "No hay factor de edad del conductor para " + driverAge + " años"));
    }

    /** Valor de {@code tariff_parameters}. */
    public BigDecimal parameter(String key) {
        return parameters.findById(key)
                .map(TariffParameter::getValue)
                .orElseThrow(() -> new TariffNotFoundException("No existe el parámetro de tarifa " + key));
    }
}
