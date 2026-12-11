import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { LOGIN_RESPONSE, QUOTE_LIST } from '../testing/api-fixtures';
import { componentTestProviders } from '../testing/test-providers';
import { routes } from './app.routes';
import { AuthStore } from './core/auth/auth.store';

describe('routes', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
    TestBed.configureTestingModule({ providers: componentTestProviders(routes) });
  });

  afterEach(() => {
    vi.useRealTimers();
    localStorage.clear();
  });

  async function navigate(url: string): Promise<string> {
    await RouterTestingHarness.create(url);
    return TestBed.inject(Router).url;
  }

  it('sin sesión, una ruta autenticada lleva a /login', async () => {
    expect(await navigate('/quotes/new')).toBe('/login');
  });

  it("con sesión, '' redirige a /quotes", async () => {
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
    expect(await navigate('/')).toBe('/quotes');
    TestBed.inject(HttpTestingController)
      .match('/api/quotes')
      .forEach((req) => req.flush(QUOTE_LIST));
  });

  it('con sesión, una ruta desconocida redirige a /quotes', async () => {
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
    expect(await navigate('/no-existe')).toBe('/quotes');
    TestBed.inject(HttpTestingController)
      .match('/api/quotes')
      .forEach((req) => req.flush(QUOTE_LIST));
  });

  it('con sesión, /login redirige a /quotes', async () => {
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
    expect(await navigate('/login')).toBe('/quotes');
    TestBed.inject(HttpTestingController)
      .match('/api/quotes')
      .forEach((req) => req.flush(QUOTE_LIST));
  });

  it('CA-UI-16 — (c) el título del documento es Cotizador Allianz', async () => {
    document.title = '';
    expect(await navigate('/login')).toBe('/login');
    expect(document.title).toBe('Cotizador Allianz');

    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
    document.title = '';
    await TestBed.inject(Router).navigateByUrl('/quotes');
    expect(TestBed.inject(Router).url).toBe('/quotes');
    expect(document.title).toBe('Cotizador Allianz');
    TestBed.inject(HttpTestingController)
      .match('/api/quotes')
      .forEach((req) => req.flush(QUOTE_LIST));
  });
});
