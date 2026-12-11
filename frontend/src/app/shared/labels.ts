import {
  BreakdownStepCode,
  PolicyStatus,
  QuoteStatus,
  VehicleTypeCode,
} from '../core/api/api.models';

// ---- Textos de códigos (04-frontend §7) ----

export const VEHICLE_TYPE_LABELS: Record<VehicleTypeCode, string> = {
  AUTO: 'Auto',
  MOTO: 'Moto',
  CAMIONETA: 'Camioneta',
  CAMION: 'Camión',
};

export const QUOTE_STATUS_LABELS: Record<QuoteStatus, string> = {
  CALCULATED: 'Calculada',
  EMITTED: 'Emitida',
  EXPIRED: 'Vencida',
};

export const POLICY_STATUS_LABELS: Record<PolicyStatus, string> = {
  ACTIVE: 'Activa',
  EXPIRED: 'Vencida',
};

export const BREAKDOWN_STEP_LABELS: Record<BreakdownStepCode, string> = {
  PLAN_BASE: 'Base del plan',
  ZONE: '× factor geográfico',
  USAGE: '× factor de uso',
  VEHICLE_AGE: '× factor de antigüedad',
  DRIVER_AGE: '× factor de edad',
};

/** Clase CSS de `app-status-chip` según el estado (04-frontend §7). */
export const STATUS_CLASSES: Record<QuoteStatus | PolicyStatus, string> = {
  CALCULATED: 'status-info',
  EMITTED: 'status-success',
  ACTIVE: 'status-success',
  EXPIRED: 'status-neutral',
};

// ---- Textos fijos de pantalla que la API no manda (04-frontend §6, manual §9) ----

export const UNDERAGE_MESSAGE = 'El cliente debe ser mayor de 18 años';
export const NO_QUOTES_MESSAGE = 'Todavía no tenés cotizaciones';
export const UNEXPECTED_ERROR_MESSAGE = 'Ocurrió un error inesperado';
/** Fecha escrita fuera del `[min]`/`[max]` del datepicker del diálogo Emitir (E4). */
export const INVALID_START_DATE_MESSAGE =
  'La fecha de inicio debe estar entre hoy y los próximos 30 días';

export function quoteSavedMessage(quoteNumber: string): string {
  return `Cotización ${quoteNumber} guardada`;
}

export function policyEmittedMessage(policyNumber: string): string {
  return `Póliza ${policyNumber} emitida correctamente`;
}

/** `minText` y `maxText` ya formateados sin decimales (`8.640.000`). */
export function valuationRangeMessage(minText: string, maxText: string): string {
  return `Mínimo $ ${minText} · Máximo $ ${maxText}`;
}

// ---- Avisos (04-frontend §2) ----

/** Acción y duración del `MatSnackBar`. */
export const SNACKBAR_ACTION = 'Cerrar';
export const SNACKBAR_DURATION_MS = 5000;
