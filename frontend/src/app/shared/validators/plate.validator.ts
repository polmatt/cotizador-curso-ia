import { AbstractControl, ValidationErrors } from '@angular/forms';

export const INVALID_PLATE_MESSAGE = 'La patente debe tener el formato ABC123';

const PLATE_PATTERN = /^[A-Z]{3}[0-9]{3}$/;

/** Patente (V6): `ABC123`, después de pasar a mayúsculas (04-frontend §5). Vacía la informa `required`. */
export function plateValidator(control: AbstractControl): ValidationErrors | null {
  const value: unknown = control.value;
  if (value == null || value === '') {
    return null;
  }
  return PLATE_PATTERN.test(String(value).toUpperCase()) ? null : { plate: INVALID_PLATE_MESSAGE };
}
