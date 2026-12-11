import { HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatCardHarness } from '@angular/material/card/testing';
import { MatInputHarness } from '@angular/material/input/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { LOGIN_RESPONSE, apiError } from '../../../testing/api-fixtures';
import { componentTestProviders } from '../../../testing/test-providers';
import { AuthStore } from '../../core/auth/auth.store';
import { Login } from './login';

@Component({ template: 'Mis cotizaciones' })
class QuotesStub {}

describe('Login', () => {
  let httpMock: HttpTestingController;
  let harness: RouterTestingHarness;
  let loader: HarnessLoader;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: componentTestProviders([
        { path: 'login', component: Login },
        { path: 'quotes', component: QuotesStub },
      ]),
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create('/login');
    loader = TestbedHarnessEnvironment.loader(harness.fixture);
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
    localStorage.clear();
  });

  async function fillAndSubmit(email: string, password: string): Promise<void> {
    await (
      await loader.getHarness(MatInputHarness.with({ selector: '[formControlName=email]' }))
    ).setValue(email);
    await (
      await loader.getHarness(MatInputHarness.with({ selector: '[formControlName=password]' }))
    ).setValue(password);
    await (await loader.getHarness(MatButtonHarness.with({ text: 'Ingresar' }))).click();
  }

  it('CA-UI-16 — (a) la tarjeta de ingreso dice Cotizador Allianz', async () => {
    const card = await loader.getHarness(MatCardHarness);
    expect(await card.getTitleText()).toBe('Cotizador Allianz');
  });

  it('Ingresar está deshabilitado mientras falte un campo', async () => {
    const button = await loader.getHarness(MatButtonHarness.with({ text: 'Ingresar' }));
    expect(await button.isDisabled()).toBe(true);
    await (
      await loader.getHarness(MatInputHarness.with({ selector: '[formControlName=email]' }))
    ).setValue('ana.torres@aseguradora.test');
    expect(await button.isDisabled()).toBe(true);
    await (
      await loader.getHarness(MatInputHarness.with({ selector: '[formControlName=password]' }))
    ).setValue('Demo2026!');
    expect(await button.isDisabled()).toBe(false);
  });

  it('CA-UI-01 — (a) 401 INVALID_CREDENTIALS: se ve "Usuario o contraseña incorrectos" y la ruta sigue en /login', async () => {
    await fillAndSubmit('ana.torres@aseguradora.test', 'demo2026!');

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      email: 'ana.torres@aseguradora.test',
      password: 'demo2026!',
    });
    req.flush(apiError('INVALID_CREDENTIALS', 'Usuario o contraseña incorrectos'), {
      status: 401,
      statusText: 'Unauthorized',
    });
    await harness.fixture.whenStable();

    const alert: HTMLElement = harness.routeNativeElement!.querySelector('[role="alert"]')!;
    expect(alert.textContent).toContain('Usuario o contraseña incorrectos');
    expect(TestBed.inject(Router).url).toBe('/login');
    expect(TestBed.inject(AuthStore).isLoggedIn()).toBe(false);
  });

  it('CA-UI-01 — (b) 200: la sesión queda guardada en AuthStore y se navega a /quotes', async () => {
    await fillAndSubmit('ana.torres@aseguradora.test', 'Demo2026!');

    httpMock.expectOne('/api/auth/login').flush(LOGIN_RESPONSE);
    await harness.fixture.whenStable();

    const store = TestBed.inject(AuthStore);
    expect(store.isLoggedIn()).toBe(true);
    expect(store.token()).toBe(LOGIN_RESPONSE.token);
    expect(store.expiresAt()).toBe('2026-11-20T18:00:00-03:00');
    expect(store.producer()).toEqual(LOGIN_RESPONSE.producer);
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/quotes'));
  });
});
