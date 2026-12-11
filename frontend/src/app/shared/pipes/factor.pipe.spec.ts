import { FactorPipe } from './factor.pipe';

describe('FactorPipe', () => {
  const pipe = new FactorPipe();

  it('1.2 → "1,20"', () => {
    expect(pipe.transform(1.2)).toBe('1,20');
  });

  it('1 → "1,00" y 0.95 → "0,95"', () => {
    expect(pipe.transform(1)).toBe('1,00');
    expect(pipe.transform(0.95)).toBe('0,95');
  });
});
