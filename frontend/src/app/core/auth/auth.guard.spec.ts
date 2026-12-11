import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { LOGIN_RESPONSE } from '../../../testing/api-fixtures';
import { authGuard, loginGuard } from './auth.guard';
import { AuthStore } from './auth.store';

@Component({ template: 'login' })
class LoginStub {}

@Component({ template: 'quotes' })
class QuotesStub {}

describe('authGuard y loginGuard', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', component: LoginStub, canActivate: [loginGuard] },
          { path: 'quotes', component: QuotesStub, canActivate: [authGuard] },
        ]),
      ],
    });
  });

  afterEach(() => {
    vi.useRealTimers();
    localStorage.clear();
  });

  it('sin sesión, una ruta autenticada lleva a /login', async () => {
    await RouterTestingHarness.create('/quotes');
    expect(TestBed.inject(Router).url).toBe('/login');
  });

  it('con sesión, la ruta autenticada se abre', async () => {
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
    await RouterTestingHarness.create('/quotes');
    expect(TestBed.inject(Router).url).toBe('/quotes');
  });

  it('con sesión, /login lleva a /quotes', async () => {
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
    await RouterTestingHarness.create('/login');
    expect(TestBed.inject(Router).url).toBe('/quotes');
  });

  it('un token que vence con la pestaña abierta manda a /login en la siguiente navegación (P13)', async () => {
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE); // vence 2026-11-20T18:00:00-03:00
    const harness = await RouterTestingHarness.create('/quotes');
    expect(TestBed.inject(Router).url).toBe('/quotes');

    vi.setSystemTime(new Date('2026-11-20T18:00:01-03:00'));
    await harness.navigateByUrl('/login');

    expect(TestBed.inject(Router).url).toBe('/login');
    await harness.navigateByUrl('/quotes');
    expect(TestBed.inject(Router).url).toBe('/login');
  });

  it('sin sesión, /login se abre', async () => {
    await RouterTestingHarness.create('/login');
    expect(TestBed.inject(Router).url).toBe('/login');
  });
});
