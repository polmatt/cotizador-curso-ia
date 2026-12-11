import { ArsPipe, formatArs, formatThousands } from './ars.pipe';

describe('ArsPipe', () => {
  const pipe = new ArsPipe();

  it('56061.72 → "$ 56.061,72"', () => {
    expect(pipe.transform(56061.72)).toBe('$ 56.061,72');
    expect(pipe.transform(27000)).toBe('$ 27.000,00');
  });

  it('con ars:0 → "$ 8.640.000"', () => {
    expect(pipe.transform(8640000, 0)).toBe('$ 8.640.000');
  });

  it("suma asegurada (ars:'auto'): sin decimales si es entera y con 2 si tiene centavos", () => {
    expect(pipe.transform(10800000, 'auto')).toBe('$ 10.800.000');
    expect(pipe.transform(10800000.1, 'auto')).toBe('$ 10.800.000,10');
  });

  it('vacío → texto vacío', () => {
    expect(pipe.transform(null)).toBe('');
  });

  it('formatThousands redondea hacia arriba en ,5 y usa separador de miles', () => {
    expect(formatThousands(12960000)).toBe('12.960.000');
    expect(formatThousands(2587.5)).toBe('2.588');
    expect(formatArs(9729.72)).toBe('$ 9.729,72');
  });
});
