package ar.com.aseguradora.cotizador.policy;

import ar.com.aseguradora.cotizador.common.BusinessRules;
import java.time.LocalDate;

/** Vigencia de la póliza (E5, P4). Java puro, sin Spring ni base de datos. */
public final class PolicyTerm {

    private PolicyTerm() {
    }

    /**
     * Fin de la póliza: el mismo día y mes del año siguiente al inicio (E5). Si empieza un 29/02, termina el 28/02 del
     * año siguiente, como {@link LocalDate#plusYears(long)} (P4).
     */
    public static LocalDate endDate(LocalDate start) {
        return start.plusYears(BusinessRules.POLICY_TERM_YEARS);
    }
}
