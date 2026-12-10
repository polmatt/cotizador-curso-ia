import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeEsAr from '@angular/common/locales/es-AR';
import {
  ApplicationConfig,
  LOCALE_ID,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideDateFnsAdapter } from '@angular/material-date-fns-adapter';
import { ErrorStateMatcher, MAT_DATE_LOCALE, MatDateFormats } from '@angular/material/core';
import { MatDatepickerIntl } from '@angular/material/datepicker';
import { MatIconRegistry } from '@angular/material/icon';
import { provideRouter } from '@angular/router';
import { es } from 'date-fns/locale';

import { routes } from './app.routes';
import { DatepickerIntlEs } from './shared/forms/datepicker-intl';
import { TouchedOrDirtyErrorStateMatcher } from './shared/forms/error-state.matcher';

registerLocaleData(localeEsAr);

/** Formato de entrada y de muestra del datepicker: dd/MM/yyyy (04-frontend §2). */
const DATE_FORMATS: MatDateFormats = {
  parse: { dateInput: 'dd/MM/yyyy' },
  display: {
    dateInput: 'dd/MM/yyyy',
    monthYearLabel: 'LLL yyyy',
    dateA11yLabel: 'PP',
    monthYearA11yLabel: 'LLLL yyyy',
  },
};

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    // authInterceptor y errorInterceptor se agregan en la etapa 7 (dependen de AuthStore).
    provideHttpClient(withInterceptors([])),
    { provide: LOCALE_ID, useValue: 'es-AR' },
    provideDateFnsAdapter(DATE_FORMATS),
    { provide: MAT_DATE_LOCALE, useValue: es },
    { provide: MatDatepickerIntl, useClass: DatepickerIntlEs },
    { provide: ErrorStateMatcher, useClass: TouchedOrDirtyErrorStateMatcher },
    provideAppInitializer(() => {
      inject(MatIconRegistry).setDefaultFontSetClass('material-symbols-outlined');
    }),
  ],
};
