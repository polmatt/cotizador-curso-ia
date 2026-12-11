import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

import { DocumentType } from '../../core/api/api.models';

export const INVALID_DOCUMENT_MESSAGE = 'El número de documento no es válido';

const DNI_PATTERN = /^[0-9]{7,8}$/;
const CUIT_PATTERN = /^[0-9]{2}-?[0-9]{8}-?[0-9]$/;
const CUIT_WEIGHTS = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];

/** DNI (C3): 7 u 8 dígitos, sin puntos ni espacios (P5). */
export function isValidDni(value: string): boolean {
  return DNI_PATTERN.test(value);
}

/** CUIT (C4): formato con o sin guiones y dígito verificador módulo 11 (03-backend §4.1, P7). */
export function isValidCuit(value: string): boolean {
  if (!CUIT_PATTERN.test(value)) {
    return false;
  }
  const digits = value.replace(/-/g, '');
  const sum = CUIT_WEIGHTS.reduce((acc, weight, i) => acc + Number(digits[i]) * weight, 0);
  const r = 11 - (sum % 11);
  if (r === 10) {
    return false;
  }
  const checkDigit = r === 11 ? 0 : r;
  return checkDigit === Number(digits[10]);
}

export function isValidDocument(type: DocumentType, value: string): boolean {
  return type === 'DNI' ? isValidDni(value) : isValidCuit(value);
}

/**
 * Valida el número según el tipo elegido en `typeControl` (04-frontend §5).
 * Un número vacío lo informa `Validators.required`; sin tipo elegido no se valida el formato.
 */
export function documentValidator(typeControl: AbstractControl<DocumentType | null>): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value: unknown = control.value;
    const type = typeControl.value;
    if (value == null || value === '' || !type) {
      return null;
    }
    return isValidDocument(type, String(value)) ? null : { document: INVALID_DOCUMENT_MESSAGE };
  };
}
