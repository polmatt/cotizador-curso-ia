import { REQUIRED_MESSAGE, fieldErrorMessage } from './field-error';

describe('fieldErrorMessage', () => {
  it('sin errores no hay mensaje', () => {
    expect(fieldErrorMessage(null)).toBeNull();
  });

  it('required → "Completá este campo"', () => {
    expect(fieldErrorMessage({ required: true })).toBe('Completá este campo');
    expect(REQUIRED_MESSAGE).toBe('Completá este campo');
  });

  it('el error de la API tiene prioridad', () => {
    expect(fieldErrorMessage({ api: 'Valor no válido', required: true })).toBe('Valor no válido');
  });

  it('el texto de un validador local se muestra tal cual', () => {
    expect(fieldErrorMessage({ plate: 'La patente debe tener el formato ABC123' })).toBe(
      'La patente debe tener el formato ABC123',
    );
  });
});
