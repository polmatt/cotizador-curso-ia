package ar.com.aseguradora.cotizador.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.DisplayName;

/** Etapa 6: vigencia de la póliza (E5, P4). Unitario, sin Spring ni base. */
class PolicyTermTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "2026-11-20, 2027-11-20",
            "2028-02-29, 2029-02-28"
    })
    @DisplayName("CA-EMI-11 — PolicyTerm.endDate: 2026-11-20 → 2027-11-20 y 2028-02-29 → 2029-02-28")
    void caEmi11EndDate(LocalDate start, LocalDate expectedEnd) {
        assertThat(PolicyTerm.endDate(start)).isEqualTo(expectedEnd);
    }
}
