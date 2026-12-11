import { formatNumber } from '@angular/common';
import { Directive, ElementRef, forwardRef, inject } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

import { APP_LOCALE } from '../locale';

interface TypedAmount {
  integer: string;
  decimals: string | null;
}

/** Lo escrito, sin separadores de miles: `.` se ignora y la primera `,` es la coma decimal (hasta 2 decimales). */
function splitTyped(raw: string): TypedAmount {
  const cleaned = raw.replace(/[^0-9,]/g, '');
  const comma = cleaned.indexOf(',');
  const integer = (comma === -1 ? cleaned : cleaned.slice(0, comma)).replace(/^0+(?=\d)/, '');
  const decimals =
    comma === -1
      ? null
      : cleaned
          .slice(comma + 1)
          .replace(/,/g, '')
          .slice(0, 2);
  return { integer, decimals };
}

/** Texto que se muestra mientras se escribe: `13000000` → `13.000.000`; `10800000,1` → `10.800.000,1`. */
export function formatTypedAmount(raw: string): string {
  const { integer, decimals } = splitTyped(raw);
  if (integer === '' && decimals === null) {
    return '';
  }
  const grouped = (integer === '' ? '0' : integer).replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return decimals === null ? grouped : `${grouped},${decimals}`;
}

/** Valor del control: `13.000.000` → `13000000`; `10.800.000,10` → `10800000.1`; vacío → `null`. */
export function parseAmount(raw: string): number | null {
  const { integer, decimals } = splitTyped(raw);
  if (integer === '' && !decimals) {
    return null;
  }
  return Number(`${integer || '0'}.${decimals || '0'}`);
}

/** Cantidad de dígitos y comas (lo que no cambia al reformatear), para ubicar el cursor. */
function significantCount(text: string): number {
  return text.replace(/[^0-9,]/g, '').length;
}

/**
 * Campo de la suma asegurada (04-frontend §2): muestra el número con separador de miles `es-AR`
 * (`10.800.000`, hasta 2 decimales) y entrega al control un `number`, o `null` si está vacío.
 */
@Directive({
  selector: 'input[appAmountInput]',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => AmountInputDirective),
      multi: true,
    },
  ],
  host: {
    inputmode: 'decimal',
    autocomplete: 'off',
    '(input)': 'handleInput()',
    '(blur)': 'handleBlur()',
  },
})
export class AmountInputDirective implements ControlValueAccessor {
  private readonly input = inject<ElementRef<HTMLInputElement>>(ElementRef).nativeElement;
  private onChange: (value: number | null) => void = () => {};
  private onTouched: () => void = () => {};

  writeValue(value: number | null | undefined): void {
    this.input.value = value == null ? '' : formatNumber(value, APP_LOCALE, '1.0-2');
  }

  registerOnChange(fn: (value: number | null) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.input.disabled = isDisabled;
  }

  protected handleInput(): void {
    const raw = this.input.value;
    const caret = this.input.selectionStart ?? raw.length;
    const before = significantCount(raw.slice(0, caret));
    const text = formatTypedAmount(raw);
    if (text !== raw) {
      this.input.value = text;
      this.restoreCaret(text, before);
    }
    this.onChange(parseAmount(text));
  }

  protected handleBlur(): void {
    this.onTouched();
  }

  private restoreCaret(text: string, significantBefore: number): void {
    if (this.input.ownerDocument.activeElement !== this.input) {
      return;
    }
    let position = 0;
    let count = 0;
    while (position < text.length && count < significantBefore) {
      if (/[0-9,]/.test(text[position])) {
        count++;
      }
      position++;
    }
    this.input.setSelectionRange(position, position);
  }
}
