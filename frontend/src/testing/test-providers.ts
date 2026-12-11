import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { EnvironmentProviders, Provider } from '@angular/core';
import { Routes, provideRouter } from '@angular/router';

import { uiProviders } from '../app/app.config';
import { authInterceptor } from '../app/core/auth/auth.interceptor';
import { errorInterceptor } from '../app/core/errors/error.interceptor';

/**
 * Providers de los tests de componentes: la configuración de la app (locale, fechas, errores de
 * campos e interceptores) con `HttpTestingController` y las rutas del test.
 */
export function componentTestProviders(routes: Routes = []): (Provider | EnvironmentProviders)[] {
  return [
    provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])),
    provideHttpClientTesting(),
    provideRouter(routes),
    ...uiProviders,
  ];
}
