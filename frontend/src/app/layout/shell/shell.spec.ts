import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatButtonHarness } from '@angular/material/button/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { LOGIN_RESPONSE } from '../../../testing/api-fixtures';
import { componentTestProviders } from '../../../testing/test-providers';
import { AuthStore } from '../../core/auth/auth.store';
import { Shell } from './shell';

@Component({ template: 'contenido' })
class Stub {}

describe('Shell', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: componentTestProviders([
        { path: 'login', component: Stub },
        { path: '', component: Shell, children: [{ path: 'quotes', component: Stub }] },
      ]),
    });
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
  });

  afterEach(() => {
    vi.useRealTimers();
    localStorage.clear();
  });

  it('muestra el nombre del productor y Salir limpia la sesión y va a /login', async () => {
    const harness = await RouterTestingHarness.create('/quotes');
    expect((harness.fixture.nativeElement as HTMLElement).textContent).toContain('Ana Torres');

    const loader = TestbedHarnessEnvironment.loader(harness.fixture);
    await (await loader.getHarness(MatButtonHarness.with({ text: 'Salir' }))).click();

    expect(TestBed.inject(AuthStore).isLoggedIn()).toBe(false);
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/login'));
  });

  it('CA-UI-16 — (b) el encabezado dice Cotizador Allianz y lleva a /quotes', async () => {
    const harness = await RouterTestingHarness.create('/quotes');
    const link: HTMLAnchorElement = (harness.fixture.nativeElement as HTMLElement).querySelector(
      'a.shell-title',
    )!;
    expect(link.textContent?.trim()).toBe('Cotizador Allianz');
    expect(link.getAttribute('href')).toBe('/quotes');
  });
});
