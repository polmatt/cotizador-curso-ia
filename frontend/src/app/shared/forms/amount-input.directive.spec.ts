import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { AmountInputDirective, formatTypedAmount, parseAmount } from './amount-input.directive';

@Component({
  imports: [ReactiveFormsModule, AmountInputDirective],
  template: `<input appAmountInput [formControl]="amount" />`,
})
class Host {
  readonly amount = new FormControl<number | null>(null);
}

describe('AmountInputDirective', () => {
  it('muestra el valor del control con separador de miles es-AR', async () => {
    const fixture = TestBed.createComponent(Host);
    fixture.componentInstance.amount.setValue(10800000);
    await fixture.whenStable();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    expect(input.value).toBe('10.800.000');

    fixture.componentInstance.amount.setValue(10800000.1);
    expect(input.value).toBe('10.800.000,1');

    fixture.componentInstance.amount.setValue(null);
    expect(input.value).toBe('');
  });

  it('al escribir entrega un number al control y reformatea el texto', async () => {
    const fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');

    input.value = '13000000';
    input.dispatchEvent(new Event('input'));
    expect(fixture.componentInstance.amount.value).toBe(13000000);
    expect(input.value).toBe('13.000.000');

    input.value = '13.000.000,5';
    input.dispatchEvent(new Event('input'));
    expect(fixture.componentInstance.amount.value).toBe(13000000.5);

    input.value = '';
    input.dispatchEvent(new Event('input'));
    expect(fixture.componentInstance.amount.value).toBeNull();
  });

  it('marca el control como touched al salir del campo', async () => {
    const fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    input.dispatchEvent(new Event('blur'));
    expect(fixture.componentInstance.amount.touched).toBe(true);
  });

  it('acepta "." como separador de miles y "," como decimal (hasta 2 decimales)', () => {
    expect(parseAmount('10.800.000')).toBe(10800000);
    expect(parseAmount('10800000,10')).toBe(10800000.1);
    expect(parseAmount('10800000,129')).toBe(10800000.12);
    expect(parseAmount('abc')).toBeNull();
    expect(formatTypedAmount('10800000,1')).toBe('10.800.000,1');
    expect(formatTypedAmount('0012')).toBe('12');
    expect(formatTypedAmount('1234,')).toBe('1.234,');
  });
});
