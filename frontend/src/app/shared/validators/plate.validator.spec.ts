import { FormControl } from '@angular/forms';

import { INVALID_PLATE_MESSAGE, plateValidator } from './plate.validator';

describe('plateValidator', () => {
  it('acepta ABC123, también en minúsculas (V6, P6)', () => {
    expect(new FormControl('ABC123', plateValidator).errors).toBeNull();
    expect(new FormControl('abc123', plateValidator).errors).toBeNull();
  });

  it('rechaza AB123CD, ABC12, 123ABC y "ABC 123" con el mensaje del manual', () => {
    for (const plate of ['AB123CD', 'ABC12', '123ABC', 'ABC 123']) {
      expect(new FormControl(plate, plateValidator).errors).toEqual({
        plate: 'La patente debe tener el formato ABC123',
      });
    }
    expect(INVALID_PLATE_MESSAGE).toBe('La patente debe tener el formato ABC123');
  });

  it('vacía no informa error de formato (lo informa required)', () => {
    expect(new FormControl('', plateValidator).errors).toBeNull();
    expect(new FormControl(null, plateValidator).errors).toBeNull();
  });
});
