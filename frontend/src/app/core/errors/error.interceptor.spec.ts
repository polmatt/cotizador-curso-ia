import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatSnackBarHarness } from '@angular/material/snack-bar/testing';
import { Router, provideRouter } from '@angular/router';

import { LOGIN_RESPONSE, apiError } from '../../../testing/api-fixtures';
import { AuthStore } from '../auth/auth.store';
import { ApiError } from './api-error';
import { errorInterceptor } from './error.interceptor';

@Component({ template: '' })
class Blank {}

describe('errorInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorInterceptor])),
        provideHttpClientTesting(),
        provideRouter([
          { path: 'login', component: Blank },
          { path: 'quotes', component: Blank },
        ]),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
    localStorage.clear();
  });

  function request(): { error: ApiError | null } {
    const result: { error: ApiError | null } = { error: null };
    http.get('/api/quotes').subscribe({ error: (e: ApiError) => (result.error = e) });
    return result;
  }

  it('convierte la respuesta de error en ApiError', () => {
    const result = request();
    httpMock
      .expectOne('/api/quotes')
      .flush(apiError('QUOTE_NOT_FOUND', 'Cotización no encontrada'), {
        status: 404,
        statusText: 'Not Found',
      });
    expect(result.error).toEqual({
      code: 'QUOTE_NOT_FOUND',
      message: 'Cotización no encontrada',
      fields: [],
    });
  });

  it('401 UNAUTHENTICATED limpia la sesión y navega a /login', async () => {
    const store = TestBed.inject(AuthStore);
    store.save(LOGIN_RESPONSE);
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/quotes');

    request();
    httpMock
      .expectOne('/api/quotes')
      .flush(apiError('UNAUTHENTICATED', 'Sesión inválida o vencida'), {
        status: 401,
        statusText: 'Unauthorized',
      });
    expect(store.isLoggedIn()).toBe(false);
    await vi.waitFor(() => expect(router.url).toBe('/login'));
  });

  it('401 INVALID_CREDENTIALS no redirige ni limpia la sesión', async () => {
    const store = TestBed.inject(AuthStore);
    store.save(LOGIN_RESPONSE);
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/quotes');

    const result = request();
    httpMock
      .expectOne('/api/quotes')
      .flush(apiError('INVALID_CREDENTIALS', 'Usuario o contraseña incorrectos'), {
        status: 401,
        statusText: 'Unauthorized',
      });
    await new Promise((resolve) => setTimeout(resolve));

    expect(result.error?.code).toBe('INVALID_CREDENTIALS');
    expect(store.isLoggedIn()).toBe(true);
    expect(router.url).toBe('/quotes');
  });

  it('500 muestra el aviso "Ocurrió un error inesperado"', async () => {
    const fixture = TestBed.createComponent(Blank);
    const loader = TestbedHarnessEnvironment.documentRootLoader(fixture);

    const result = request();
    httpMock
      .expectOne('/api/quotes')
      .flush(apiError('INTERNAL_ERROR', 'Ocurrió un error inesperado'), {
        status: 500,
        statusText: 'Internal Server Error',
      });

    const snackBar = await loader.getHarness(MatSnackBarHarness);
    expect(await snackBar.getMessage()).toBe('Ocurrió un error inesperado');
    expect(await snackBar.getActionDescription()).toBe('Cerrar');
    expect(result.error?.code).toBe('INTERNAL_ERROR');
  });

  it('un error de red muestra el mismo aviso', async () => {
    const fixture = TestBed.createComponent(Blank);
    const loader = TestbedHarnessEnvironment.documentRootLoader(fixture);

    request();
    httpMock.expectOne('/api/quotes').error(new ProgressEvent('error'), { status: 0 });

    const snackBar = await loader.getHarness(MatSnackBarHarness);
    expect(await snackBar.getMessage()).toBe('Ocurrió un error inesperado');
  });
});
