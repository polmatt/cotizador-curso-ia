import { RatePipe } from './rate.pipe';

describe('RatePipe', () => {
  const pipe = new RatePipe();

  it('0.0025 → "0,25 %"', () => {
    expect(pipe.transform(0.0025)).toBe('0,25 %');
  });

  it('0.21 → "21 %"', () => {
    expect(pipe.transform(0.21)).toBe('21 %');
  });

  it('las tasas del manual 7.2: 0,10 %, 0,25 % y 0,45 %', () => {
    expect(pipe.transform(0.001)).toBe('0,10 %');
    expect(pipe.transform(0.0045)).toBe('0,45 %');
  });
});
