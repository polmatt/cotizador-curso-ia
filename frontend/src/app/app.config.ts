import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  ApplicationConfig,
  EnvironmentProviders,
  LOCALE_ID,
  Provider,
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
import { authInterceptor } from './core/auth/auth.interceptor';
import { errorInterceptor } from './core/errors/error.interceptor';
import { DatepickerIntlEs } from './shared/forms/datepicker-intl';
import { TouchedOrDirtyErrorStateMatcher } from './shared/forms/error-state.matcher';
// shared/locale registra los datos de es-AR (registerLocaleData) al importarse.
import { APP_LOCALE } from './shared/locale';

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

/**
 * Locale, fechas del datepicker y errores de los campos (04-frontend §2).
 * Los usan la aplicación y los tests de componentes, para probar con la misma configuración.
 */
export const uiProviders: (Provider | EnvironmentProviders)[] = [
  { provide: LOCALE_ID, useValue: APP_LOCALE },
  provideDateFnsAdapter(DATE_FORMATS),
  { provide: MAT_DATE_LOCALE, useValue: es },
  { provide: MatDatepickerIntl, useClass: DatepickerIntlEs },
  { provide: ErrorStateMatcher, useClass: TouchedOrDirtyErrorStateMatcher },
];

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])),
    ...uiProviders,
    provideAppInitializer(() => {
      inject(MatIconRegistry).setDefaultFontSetClass('material-symbols-outlined');
    }),
  ],
};
