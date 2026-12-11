import { FormControl } from '@angular/forms';

import { DocumentType } from '../../core/api/api.models';
import {
  INVALID_DOCUMENT_MESSAGE,
  documentValidator,
  isValidCuit,
  isValidDni,
} from './document.validator';

describe('documentValidator', () => {
  it('DNI de 7 u 8 dígitos es válido (C3)', () => {
    expect(isValidDni('30123456')).toBe(true);
    expect(isValidDni('8765432')).toBe(true);
  });

  it('DNI con 6 o 9 dígitos, con puntos o con letras no es válido (C3, P5)', () => {
    for (const dni of ['123456', '123456789', '30.123.456', '3012345A']) {
      expect(isValidDni(dni)).toBe(false);
    }
  });

  it('CUIT con y sin guiones y dígito verificador correcto es válido (C4)', () => {
    expect(isValidCuit('30-71234567-1')).toBe(true);
    expect(isValidCuit('30712345671')).toBe(true);
    expect(isValidCuit('30709876542')).toBe(true);
    expect(isValidCuit('20-12345678-6')).toBe(true);
  });

  it('CUIT con dígito verificador incorrecto, mal formado o con resultado 10 no es válido (C4, P7)', () => {
    for (const cuit of [
      '30-71234567-2',
      '3071234567',
      '30-7123456-71',
      '20000000010',
      '20-00000001-5',
      '20000000019',
    ]) {
      expect(isValidCuit(cuit)).toBe(false);
    }
  });

  it('valida según el tipo elegido y no informa nada si el número está vacío o falta el tipo', () => {
    const type = new FormControl<DocumentType | null>('DNI');
    const number = new FormControl('30123456', documentValidator(type));
    expect(number.errors).toBeNull();

    number.setValue('30-71234567-1');
    expect(number.errors).toEqual({ document: INVALID_DOCUMENT_MESSAGE });

    type.setValue('CUIT');
    number.updateValueAndValidity();
    expect(number.errors).toBeNull();

    number.setValue('');
    expect(number.errors).toBeNull();

    type.setValue(null);
    number.setValue('abc');
    expect(number.errors).toBeNull();
  });

  it('el mensaje es el del manual §9', () => {
    expect(INVALID_DOCUMENT_MESSAGE).toBe('El número de documento no es válido');
  });
});
