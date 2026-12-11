import { formatNumber } from '@angular/common';
import { Pipe, PipeTransform } from '@angular/core';

import { APP_LOCALE } from '../locale';

/** Factor con 2 decimales: `1.2` → `1,20` (04-frontend §5). */
@Pipe({ name: 'factor' })
export class FactorPipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    return value == null ? '' : formatNumber(value, APP_LOCALE, '1.2-2');
  }
}
