import { ValidationErrors } from '@angular/forms';

export const REQUIRED_MESSAGE = 'Completá este campo';

/**
 * Texto del `<mat-error>` de un campo (04-frontend §5 y §6): primero el error que mandó la API
 * (`{ api: message }`), después "Completá este campo" y por último el texto del validador local.
 */
export function fieldErrorMessage(errors: ValidationErrors | null | undefined): string | null {
  if (!errors) {
    return null;
  }
  const api: unknown = errors['api'];
  if (typeof api === 'string') {
    return api;
  }
  if (errors['required']) {
    return REQUIRED_MESSAGE;
  }
  const message = Object.values(errors).find((value): value is string => typeof value === 'string');
  return message ?? null;
}
