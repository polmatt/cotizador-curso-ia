import { Routes } from '@angular/router';

import { authGuard, loginGuard } from './core/auth/auth.guard';
import { Shell } from './layout/shell/shell';
import { APP_TITLE } from './shared/app-title';

/** Rutas (04-frontend §3). Las autenticadas van dentro del shell. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'quotes' },
  {
    path: 'login',
    title: APP_TITLE,
    canActivate: [loginGuard],
    loadComponent: () => import('./features/login/login').then((m) => m.Login),
  },
  {
    path: '',
    component: Shell,
    title: APP_TITLE,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      {
        path: 'quotes',
        loadComponent: () =>
          import('./features/quotes/quote-list/quote-list').then((m) => m.QuoteList),
      },
      {
        path: 'quotes/new',
        loadComponent: () =>
          import('./features/quotes/quote-new/quote-new').then((m) => m.QuoteNew),
      },
      {
        path: 'quotes/:number',
        loadComponent: () =>
          import('./features/quotes/quote-detail/quote-detail').then((m) => m.QuoteDetail),
      },
      {
        path: 'policies/:number',
        loadComponent: () =>
          import('./features/policies/policy-detail/policy-detail').then((m) => m.PolicyDetail),
      },
    ],
  },
  { path: '**', redirectTo: 'quotes' },
];
