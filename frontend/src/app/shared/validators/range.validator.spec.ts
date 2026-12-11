import { FormControl } from '@angular/forms';

import { rangeMessage, rangeValidator } from './range.validator';

describe('rangeValidator', () => {
  const validator = rangeValidator(8640000, 12960000);
  const message = 'La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000';

  it('acepta los extremos del rango (S5)', () => {
    expect(new FormControl(8640000, validator).errors).toBeNull();
    expect(new FormControl(12960000, validator).errors).toBeNull();
    expect(new FormControl(10800000, validator).errors).toBeNull();
  });

  it('fuera del rango informa el mensaje del manual §9', () => {
    expect(new FormControl(8639999, validator).errors).toEqual({ range: message });
    expect(new FormControl(12960001, validator).errors).toEqual({ range: message });
    expect(new FormControl(13000000, validator).errors).toEqual({ range: message });
  });

  it('vacío no informa error de rango (lo informa required)', () => {
    expect(new FormControl(null, validator).errors).toBeNull();
  });

  it('formatea mínimo y máximo sin decimales y con separador de miles', () => {
    expect(rangeMessage(2070000, 3106000)).toBe(
      'La suma asegurada debe estar entre $ 2.070.000 y $ 3.106.000',
    );
  });
});
