import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { SNACKBAR_ACTION, SNACKBAR_DURATION_MS } from '../../shared/labels';
import { AuthStore } from '../auth/auth.store';
import { UNAUTHENTICATED_CODE, UNEXPECTED_ERROR_CODE, toApiError } from './api-error';

/**
 * Convierte los errores HTTP en `ApiError` (04-frontend §3 y §6):
 * - 401 `UNAUTHENTICATED` → limpia la sesión y va a `/login`.
 * - 500 o error de red → aviso "Ocurrió un error inesperado".
 * El resto (por ejemplo 401 `INVALID_CREDENTIALS` del login) lo resuelve la pantalla.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const authStore = inject(AuthStore);
  const router = inject(Router);
  const snackBar = inject(MatSnackBar);

  return next(req).pipe(
    catchError((response: unknown) => {
      if (!(response instanceof HttpErrorResponse)) {
        return throwError(() => response);
      }
      const error = toApiError(response);
      if (response.status === 401 && error.code === UNAUTHENTICATED_CODE) {
        authStore.clear();
        void router.navigateByUrl('/login');
      } else if (error.code === UNEXPECTED_ERROR_CODE) {
        snackBar.open(error.message, SNACKBAR_ACTION, { duration: SNACKBAR_DURATION_MS });
      }
      return throwError(() => error);
    }),
  );
};
