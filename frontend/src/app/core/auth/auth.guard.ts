import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthStore } from './auth.store';

/** Rutas autenticadas: sin sesión válida, va a `/login` (04-frontend §3). */
export const authGuard: CanActivateFn = () =>
  inject(AuthStore).isLoggedIn() ? true : inject(Router).createUrlTree(['/login']);

/** `/login`: si ya hay sesión, va a `/quotes` (04-frontend §3). */
export const loginGuard: CanActivateFn = () =>
  inject(AuthStore).isLoggedIn() ? inject(Router).createUrlTree(['/quotes']) : true;
