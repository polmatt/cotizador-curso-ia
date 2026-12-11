import { formatNumber } from '@angular/common';
import { Pipe, PipeTransform } from '@angular/core';

import { APP_LOCALE } from '../locale';

/**
 * Tasa como porcentaje (04-frontend §5): `0.0025` → `0,25 %`; `0.21` → `21 %`.
 * Un porcentaje con decimales se muestra con 2, como en el manual 7.2 (`0,10 %`).
 */
@Pipe({ name: 'rate' })
export class RatePipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    if (value == null) {
      return '';
    }
    const percent = Math.round(value * 1_000_000) / 10_000; // evita 0.21 × 100 = 21.000000000000004
    const digits = Number.isInteger(percent) ? '1.0-0' : '1.2-2';
    return `${formatNumber(percent, APP_LOCALE, digits)} %`;
  }
}
