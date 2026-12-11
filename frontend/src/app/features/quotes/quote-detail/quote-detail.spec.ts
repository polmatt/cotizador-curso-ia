import { HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatDialogHarness } from '@angular/material/dialog/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { IN1_QUOTE_DETAIL, apiError, dataValue } from '../../../../testing/api-fixtures';
import { componentTestProviders } from '../../../../testing/test-providers';
import { QuoteDetail as QuoteDetailResponse } from '../../../core/api/api.models';
import { QuoteDetail } from './quote-detail';

@Component({ template: '' })
class Stub {}

const DETAIL_URL = '/api/quotes/COT-2026-000001';

describe('QuoteDetail', () => {
  let httpMock: HttpTestingController;
  let harness: RouterTestingHarness;
  let loader: HarnessLoader;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    TestBed.configureTestingModule({
      providers: componentTestProviders([
        { path: 'quotes', component: Stub },
        { path: 'quotes/:number', component: QuoteDetail },
        { path: 'policies/:number', component: Stub },
      ]),
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    loader = TestbedHarnessEnvironment.loader(harness.fixture);
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
  });

  async function open(detail: QuoteDetailResponse): Promise<void> {
    void harness.navigateByUrl('/quotes/COT-2026-000001');
    await vi.waitFor(() => httpMock.expectOne({ method: 'GET', url: DETAIL_URL }).flush(detail));
    await harness.fixture.whenStable();
  }

  function emitButton(): Promise<MatButtonHarness> {
    return loader.getHarness(MatButtonHarness.with({ text: 'Emitir póliza' }));
  }

  function element(): HTMLElement {
    return harness.fixture.nativeElement as HTMLElement;
  }

  it('CA-UI-09 — (a) CALCULATED: Emitir póliza habilitado', async () => {
    await open(IN1_QUOTE_DETAIL);

    expect(await (await emitButton()).isDisabled()).toBe(false);
    expect(element().querySelector('.policy-link')).toBeNull();
  });

  it('CA-UI-09 — (b) EMITTED: Emitir póliza deshabilitado y "POL-2026-000001" enlaza a /policies/POL-2026-000001', async () => {
    await open({ ...IN1_QUOTE_DETAIL, status: 'EMITTED', policyNumber: 'POL-2026-000001' });

    expect(await (await emitButton()).isDisabled()).toBe(true);
    const link = element().querySelector<HTMLAnchorElement>('.policy-link')!;
    expect(link.textContent?.trim()).toBe('POL-2026-000001');
    expect(link.getAttribute('href')).toBe('/policies/POL-2026-000001');
    expect(link.parentElement?.textContent?.replace(/\s+/g, ' ').trim()).toBe(
      'Póliza POL-2026-000001',
    );

    link.click();
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/policies/POL-2026-000001'));
  });

  it('CA-UI-09 — (c) EXPIRED: Emitir póliza deshabilitado', async () => {
    await open({ ...IN1_QUOTE_DETAIL, status: 'EXPIRED' });

    expect(await (await emitButton()).isDisabled()).toBe(true);
  });

  it('CA-UI-11 — (b) después de 409 QUOTE_ALREADY_EMITTED, al cerrar el diálogo se vuelve a pedir el detalle', async () => {
    await open(IN1_QUOTE_DETAIL);
    await (await emitButton()).click();

    const dialog = await TestbedHarnessEnvironment.documentRootLoader(harness.fixture).getHarness(
      MatDialogHarness,
    );
    await (await dialog.getHarness(MatButtonHarness.with({ text: 'Confirmar' }))).click();
    httpMock
      .expectOne({ method: 'POST', url: `${DETAIL_URL}/policy` })
      .flush(
        apiError(
          'QUOTE_ALREADY_EMITTED',
          'Esta cotización ya fue emitida (póliza POL-2026-000001)',
        ),
        { status: 409, statusText: 'Conflict' },
      );
    expect(await dialog.getText()).toContain(
      'Esta cotización ya fue emitida (póliza POL-2026-000001)',
    );

    await (await dialog.getHarness(MatButtonHarness.with({ text: 'Cancelar' }))).click();

    await vi.waitFor(() =>
      httpMock
        .expectOne({ method: 'GET', url: DETAIL_URL })
        .flush({ ...IN1_QUOTE_DETAIL, status: 'EMITTED', policyNumber: 'POL-2026-000001' }),
    );
    await harness.fixture.whenStable();
    expect(await (await emitButton()).isDisabled()).toBe(true);
    expect(element().querySelector('.policy-link')?.textContent?.trim()).toBe('POL-2026-000001');
  });

  it('cancelar el diálogo sin errores no recarga el detalle', async () => {
    await open(IN1_QUOTE_DETAIL);
    await (await emitButton()).click();
    const rootLoader = TestbedHarnessEnvironment.documentRootLoader(harness.fixture);
    const dialog = await rootLoader.getHarness(MatDialogHarness);

    await (await dialog.getHarness(MatButtonHarness.with({ text: 'Cancelar' }))).click();
    await vi.waitFor(async () =>
      expect(await rootLoader.getAllHarnesses(MatDialogHarness)).toHaveLength(0),
    );

    httpMock.expectNone(DETAIL_URL);
  });

  it('muestra número, estado, fechas, los bloques de solo lectura y el desglose', async () => {
    await open(IN1_QUOTE_DETAIL);

    const text = element().textContent?.replace(/\s+/g, ' ') ?? '';
    expect(text).toContain('Cotización COT-2026-000001');
    expect(text).toContain('Calculada');
    expect(dataValue(element(), 'Fecha de creación')).toBe('20/11/2026');
    expect(dataValue(element(), 'Fecha de vencimiento')).toBe('05/12/2026');
    expect(dataValue(element(), 'Nombre')).toBe('Lucía');
    expect(dataValue(element(), 'Tipo de vehículo')).toBe('Auto');
    expect(dataValue(element(), 'Año de fabricación')).toBe('2018');
    expect(dataValue(element(), 'Marca')).toBe('Volkswagen');
    expect(dataValue(element(), 'Modelo')).toBe('Gol');
    expect(dataValue(element(), 'Versión')).toBe('Base');
    expect(dataValue(element(), 'Tipo de uso')).toBe('Particular');
    expect(dataValue(element(), 'Patente')).toBe('ABC123');
    expect(dataValue(element(), 'Plan')).toContain('Terceros completo');
    expect(dataValue(element(), 'Suma asegurada')).toBe('$ 10.800.000');
    expect(text).toContain('$ 10.800.000 × 0,25 %');
    expect(text).toContain('$ 56.061,72');
  });

  it('404: "Cotización no encontrada" y un enlace a Mis cotizaciones', async () => {
    void harness.navigateByUrl('/quotes/COT-2026-999999');
    await vi.waitFor(() =>
      httpMock
        .expectOne('/api/quotes/COT-2026-999999')
        .flush(apiError('QUOTE_NOT_FOUND', 'Cotización no encontrada'), {
          status: 404,
          statusText: 'Not Found',
        }),
    );
    await harness.fixture.whenStable();

    expect(element().querySelector('[role="alert"]')?.textContent).toContain(
      'Cotización no encontrada',
    );
    const link = element().querySelector<HTMLAnchorElement>('a[href="/quotes"]');
    expect(link?.textContent?.trim()).toBe('Mis cotizaciones');
  });
});
