import { formatNumber } from '@angular/common';
import { Pipe, PipeTransform } from '@angular/core';

import { APP_LOCALE } from '../locale';

/**
 * Decimales del importe: `2` (por defecto, `$ 56.061,72`), `0` (`$ 8.640.000`)
 * o `'auto'`: sin decimales si es entero y con 2 si tiene centavos (suma asegurada, 04-frontend §5).
 */
export type ArsDecimals = 0 | 2 | 'auto';

/** Número con separador de miles `es-AR` y sin decimales (`8.640.000`), redondeado hacia arriba en ,5. */
export function formatThousands(value: number): string {
  return formatNumber(value, APP_LOCALE, '1.0-0');
}

/** `56061.72` → `$ 56.061,72` (04-frontend §5). */
export function formatArs(value: number, decimals: ArsDecimals = 2): string {
  const digits = decimals === 'auto' ? (Number.isInteger(value) ? 0 : 2) : decimals;
  return `$ ${formatNumber(value, APP_LOCALE, `1.${digits}-${digits}`)}`;
}

@Pipe({ name: 'ars' })
export class ArsPipe implements PipeTransform {
  transform(value: number | null | undefined, decimals: ArsDecimals = 2): string {
    return value == null ? '' : formatArs(value, decimals);
  }
}
