import { registerLocaleData } from '@angular/common';
import localeEsAr from '@angular/common/locales/es-AR';

/** Locale de la aplicación (04-frontend §2). Los formatos de importes y fechas lo usan. */
export const APP_LOCALE = 'es-AR';

registerLocaleData(localeEsAr);
