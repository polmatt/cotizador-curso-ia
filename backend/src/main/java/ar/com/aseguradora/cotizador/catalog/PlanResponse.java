package ar.com.aseguradora.cotizador.catalog;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Plan: {@code { code, name, description, monthlyRate }} (02-api §5). La tasa va con 4 decimales. */
public record PlanResponse(String code, String name, String description, BigDecimal monthlyRate) {

    private static final int RATE_SCALE = 4;

    static PlanResponse from(Plan plan) {
        return new PlanResponse(plan.getCode(), plan.getName(), plan.getDescription(),
                plan.getMonthlyRate().setScale(RATE_SCALE, RoundingMode.UNNECESSARY));
    }
}
