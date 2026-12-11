import { HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HarnessLoader, TestKey } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatTableHarness } from '@angular/material/table/testing';
import { Router } from '@angular/router';

import { QUOTE_LIST } from '../../../../testing/api-fixtures';
import { componentTestProviders } from '../../../../testing/test-providers';
import { QuoteList } from './quote-list';

@Component({ template: '' })
class Stub {}

describe('QuoteList', () => {
  let fixture: ComponentFixture<QuoteList>;
  let loader: HarnessLoader;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    TestBed.configureTestingModule({
      providers: componentTestProviders([
        { path: 'quotes/new', component: Stub },
        { path: 'quotes/:number', component: Stub },
      ]),
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(QuoteList);
    loader = TestbedHarnessEnvironment.loader(fixture);
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
  });

  async function respond(body: object): Promise<void> {
    httpMock.expectOne({ method: 'GET', url: '/api/quotes' }).flush(body);
    await fixture.whenStable();
  }

  it('CA-UI-12 — (a) la lista de 02-api §6.6 se ve como una fila con sus 7 columnas', async () => {
    await respond(QUOTE_LIST);

    const table = await loader.getHarness(MatTableHarness);
    expect(await table.getCellTextByIndex()).toEqual([
      [
        'COT-2026-000001',
        '20/11/2026',
        'Lucía Fernández',
        'Auto · Volkswagen Gol',
        'Terceros completo',
        '$ 56.061,72',
        'Calculada',
      ],
    ]);
    const headers = await (await table.getHeaderRows())[0].getCellTextByIndex();
    expect(headers).toEqual([
      'Número',
      'Fecha',
      'Cliente',
      'Vehículo',
      'Plan',
      'Total mensual',
      'Estado',
    ]);
  });

  it('CA-UI-12 — (b) clic en la fila navega a /quotes/COT-2026-000001', async () => {
    await respond(QUOTE_LIST);

    const [row] = await (await loader.getHarness(MatTableHarness)).getRows();
    await (await row.host()).click();

    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/quotes/COT-2026-000001'));
  });

  it('la fila también se abre con Enter (04-frontend §4.5)', async () => {
    await respond(QUOTE_LIST);

    const [row] = await (await loader.getHarness(MatTableHarness)).getRows();
    const host = await row.host();
    expect(await host.getAttribute('tabindex')).toBe('0');
    await host.sendKeys(TestKey.ENTER);

    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/quotes/COT-2026-000001'));
  });

  it('CA-UI-12 — (c) con [] se ve "Todavía no tenés cotizaciones"', async () => {
    await respond([]);

    expect(fixture.nativeElement.textContent).toContain('Todavía no tenés cotizaciones');
    expect(await loader.getAllHarnesses(MatTableHarness)).toHaveLength(0);
  });

  it('el botón Nueva cotización lleva a /quotes/new', async () => {
    await respond(QUOTE_LIST);

    await (await loader.getHarness(MatButtonHarness.with({ text: 'Nueva cotización' }))).click();

    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/quotes/new'));
  });
});
