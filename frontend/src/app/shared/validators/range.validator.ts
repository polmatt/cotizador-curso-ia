import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

import { formatThousands } from '../pipes/ars.pipe';

/** "La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000" (manual §9, S5). */
export function rangeMessage(min: number, max: number): string {
  return `La suma asegurada debe estar entre $ ${formatThousands(min)} y $ ${formatThousands(max)}`;
}

/** `min <= valor <= max` (04-frontend §5). Vacío lo informa `required`. */
export function rangeValidator(min: number, max: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value: unknown = control.value;
    if (value == null || value === '') {
      return null;
    }
    const amount = Number(value);
    return amount >= min && amount <= max ? null : { range: rangeMessage(min, max) };
  };
}
