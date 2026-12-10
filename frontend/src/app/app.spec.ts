import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ErrorStateMatcher } from '@angular/material/core';
import { MatDatepickerIntl } from '@angular/material/datepicker';

import { App } from './app';
import { appConfig } from './app.config';
import { DatepickerIntlEs } from './shared/forms/datepicker-intl';
import { TouchedOrDirtyErrorStateMatcher } from './shared/forms/error-state.matcher';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [...appConfig.providers],
    }).compileComponents();
  });

  it('se crea la aplicación', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('usa el locale es-AR', () => {
    expect(TestBed.inject(LOCALE_ID)).toBe('es-AR');
  });

  it('registra el matcher de errores y los textos del calendario en español', () => {
    expect(TestBed.inject(ErrorStateMatcher)).toBeInstanceOf(TouchedOrDirtyErrorStateMatcher);
    expect(TestBed.inject(MatDatepickerIntl)).toBeInstanceOf(DatepickerIntlEs);
  });
});
