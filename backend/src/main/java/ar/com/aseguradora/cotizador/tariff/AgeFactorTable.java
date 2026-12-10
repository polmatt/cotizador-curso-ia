package ar.com.aseguradora.cotizador.tariff;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Tabla de factores por tramos de edad (01-modelo §3.8): {@code vehicle_age_factors} (manual 7.5) y
 * {@code driver_age_factors} (manual 7.6). Java puro: los tramos los carga {@code TariffService} desde la base.
 * Un tramo contiene la edad si {@code min_age <= edad AND (max_age IS NULL OR edad <= max_age)}.
 */
public final class AgeFactorTable {

    /** Un tramo: {@code maxAge = null} significa sin tope ("11 años o más", "70 o más"). */
    public record Bracket(int minAge, Integer maxAge, BigDecimal factor) {

        public Bracket {
            Objects.requireNonNull(factor, "factor");
        }

        boolean contains(int age) {
            return minAge <= age && (maxAge == null || age <= maxAge);
        }
    }

    private final List<Bracket> brackets;

    public AgeFactorTable(List<Bracket> brackets) {
        this.brackets = List.copyOf(brackets);
    }

    /** Factor del tramo que contiene la edad; vacío si ningún tramo la contiene (error de datos). */
    public Optional<BigDecimal> factorFor(int age) {
        return brackets.stream()
                .filter(bracket -> bracket.contains(age))
                .map(Bracket::factor)
                .findFirst();
    }

    /**
     * Factor de edad del conductor (manual 7.6, 03-backend §4.2): persona física, el tramo de su edad; empresa
     * (sin edad, {@code age = null}), {@code COMPANY_DRIVER_FACTOR}.
     */
    public static Optional<BigDecimal> driverFactor(Integer age, AgeFactorTable table, BigDecimal companyFactor) {
        if (age == null) {
            return Optional.of(Objects.requireNonNull(companyFactor, "companyFactor"));
        }
        return table.factorFor(age);
    }
}
