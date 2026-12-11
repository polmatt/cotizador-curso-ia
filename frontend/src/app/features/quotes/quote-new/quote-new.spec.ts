import { HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatFormFieldHarness } from '@angular/material/form-field/testing';
import { MatInputHarness } from '@angular/material/input/testing';
import { MatSelectHarness } from '@angular/material/select/testing';
import { MatSnackBarHarness } from '@angular/material/snack-bar/testing';
import { Router } from '@angular/router';

import {
  AUTO_BRANDS,
  AUTO_USAGE_TYPES,
  GOL_BASE_2018_VALUATION,
  GOL_VERSIONS,
  IN1_CALCULATION,
  IN1_QUOTE_DETAIL,
  LUCIA,
  MOTO_USAGE_TYPES,
  PLANS,
  POLO_BASE_2018_VALUATION,
  POLO_VERSIONS,
  TOMAS,
  VEHICLE_TYPES,
  VW_MODELS_2018,
  YEARS,
  apiError,
} from '../../../../testing/api-fixtures';
import { componentTestProviders } from '../../../../testing/test-providers';
import { QuoteInput } from '../../../core/api/api.models';
import { QuoteNew } from './quote-new';

@Component({ template: '' })
class Stub {}

/** IN-1 (06 §1): el `QuoteInput` del Ejemplo 1 del manual. */
const IN1: QuoteInput = {
  documentType: 'DNI',
  documentNumber: '30123456',
  vehicleType: 'AUTO',
  year: 2018,
  versionId: 5,
  usageType: 'PRIVATE',
  plate: 'ABC123',
  planCode: 'THIRD_PARTY_FULL',
  insuredAmount: 10800000,
};

describe('QuoteNew', () => {
  let fixture: ComponentFixture<QuoteNew>;
  let loader: HarnessLoader;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    TestBed.configureTestingModule({
      providers: componentTestProviders([{ path: 'quotes/:number', component: Stub }]),
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(QuoteNew);
    loader = TestbedHarnessEnvironment.loader(fixture);
    httpMock.expectOne('/api/catalog/vehicle-types').flush(VEHICLE_TYPES);
    httpMock.expectOne('/api/catalog/years').flush(YEARS);
    httpMock.expectOne('/api/catalog/plans').flush(PLANS);
    await fixture.whenStable();
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
  });

  // ---- Helpers ----

  function select(name: string): Promise<MatSelectHarness> {
    return loader.getHarness(MatSelectHarness.with({ selector: `[formControlName="${name}"]` }));
  }

  function input(name: string): Promise<MatInputHarness> {
    return loader.getHarness(MatInputHarness.with({ selector: `[formControlName="${name}"]` }));
  }

  function field(label: string): Promise<MatFormFieldHarness> {
    return loader.getHarness(MatFormFieldHarness.with({ floatingLabelText: label }));
  }

  function button(text: string): Promise<MatButtonHarness> {
    return loader.getHarness(MatButtonHarness.with({ text }));
  }

  async function buttonExists(text: string): Promise<boolean> {
    return (await loader.getAllHarnesses(MatButtonHarness.with({ text }))).length > 0;
  }

  async function choose(name: string, text: string | RegExp): Promise<void> {
    await (await select(name)).clickOptions({ text });
  }

  /** Responde la petición GET con esa URL exacta (incluidos los parámetros). */
  async function respond(urlWithParams: string, body: object): Promise<void> {
    httpMock
      .expectOne((req) => req.method === 'GET' && req.urlWithParams === urlWithParams)
      .flush(body);
    await fixture.whenStable();
  }

  async function respondError(urlWithParams: string, status: number, body: object): Promise<void> {
    httpMock
      .expectOne((req) => req.urlWithParams === urlWithParams)
      .flush(body, { status, statusText: 'Error' });
    await fixture.whenStable();
  }

  async function searchCustomer(type: 'DNI' | 'CUIT', number: string): Promise<void> {
    await choose('documentType', type);
    await (await input('documentNumber')).setValue(number);
    await (await button('Buscar')).click();
  }

  async function findLucia(): Promise<void> {
    await searchCustomer('DNI', '30123456');
    await respond('/api/customers?documentType=DNI&documentNumber=30123456', LUCIA);
  }

  /** AUTO / 2018 / Volkswagen / <modelo> / Base, con la valuación cargada. */
  async function chooseVehicle(model: 'Gol' | 'Polo'): Promise<void> {
    await choose('vehicleType', 'Auto');
    await respond('/api/catalog/usage-types?vehicleType=AUTO', AUTO_USAGE_TYPES);
    await choose('year', '2018');
    await respond('/api/catalog/brands?vehicleType=AUTO&year=2018', AUTO_BRANDS);
    await choose('brandId', 'Volkswagen');
    await respond('/api/catalog/models?vehicleType=AUTO&year=2018&brandId=2', VW_MODELS_2018);
    await choose('modelId', model);
    if (model === 'Gol') {
      await respond('/api/catalog/versions?modelId=3', GOL_VERSIONS);
      await choose('versionId', 'Base');
      await respond('/api/valuations?versionId=5&year=2018', GOL_BASE_2018_VALUATION);
    } else {
      await respond('/api/catalog/versions?modelId=4', POLO_VERSIONS);
      await choose('versionId', 'Base');
      await respond('/api/valuations?versionId=7&year=2018', POLO_BASE_2018_VALUATION);
    }
  }

  /** Completa IN-1 (la suma queda en la sugerida, 10.800.000). */
  async function fillIn1(): Promise<void> {
    await findLucia();
    await chooseVehicle('Gol');
    await choose('usageType', 'Particular');
    await (await input('plate')).setValue('ABC123');
    await choose('planCode', /^Terceros completo/);
  }

  async function calculateIn1(): Promise<QuoteInput> {
    await (await button('Cotizar')).click();
    const req = httpMock.expectOne({ method: 'POST', url: '/api/quotes/calculate' });
    const body = req.request.body as QuoteInput;
    req.flush(IN1_CALCULATION);
    await fixture.whenStable();
    return body;
  }

  async function blockControlsDisabled(block: string): Promise<boolean[]> {
    const blockLoader = await loader.getChildLoader(block);
    const selects = await blockLoader.getAllHarnesses(MatSelectHarness);
    const inputs = await blockLoader.getAllHarnesses(MatInputHarness);
    return Promise.all([...selects, ...inputs].map((h) => h.isDisabled()));
  }

  function text(): string {
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }

  function breakdownRows(): string[][] {
    const rows = (fixture.nativeElement as HTMLElement).querySelectorAll(
      'app-quote-breakdown tbody tr',
    );
    return Array.from(rows).map((row) =>
      Array.from(row.querySelectorAll('td')).map((td) =>
        (td.textContent ?? '').replace(/\s+/g, ' ').trim(),
      ),
    );
  }

  // ---- Criterios ----

  it('CA-UI-02 — DNI 11111111 → 404 CUSTOMER_NOT_FOUND: se ve "Cliente no encontrado" y Vehículo y Plan quedan deshabilitados', async () => {
    await searchCustomer('DNI', '11111111');
    await respondError(
      '/api/customers?documentType=DNI&documentNumber=11111111',
      404,
      apiError('CUSTOMER_NOT_FOUND', 'Cliente no encontrado'),
    );

    const alert = (fixture.nativeElement as HTMLElement).querySelector(
      '.customer-block [role="alert"]',
    );
    expect(alert?.textContent).toContain('Cliente no encontrado');
    const vehicle = await blockControlsDisabled('.vehicle-block');
    const plan = await blockControlsDisabled('.plan-block');
    expect(vehicle).toHaveLength(7);
    expect(plan).toHaveLength(2);
    expect([...vehicle, ...plan].every((disabled) => disabled)).toBe(true);
  });

  it('CA-UI-03 — DNI 30123456 → Lucía: datos de solo lectura y el bloque Vehículo se habilita', async () => {
    await findLucia();

    const data = (fixture.nativeElement as HTMLElement).querySelector('app-customer-data')!;
    const values = Array.from(data.querySelectorAll('dd')).map((dd) => dd.textContent?.trim());
    expect(values).toEqual([
      'Lucía',
      'Fernández',
      '15/03/2004',
      '22',
      'lucia.fernandez@correo.test',
      '11 4555-0101',
      'Av. Corrientes 1234, piso 3 A',
      'CABA',
      'CABA',
    ]);
    expect(data.querySelectorAll('input, textarea, select, mat-select')).toHaveLength(0);
    const inputValues = await Promise.all(
      (await loader.getAllHarnesses(MatInputHarness)).map((h) => h.getValue()),
    );
    for (const value of values) {
      expect(inputValues).not.toContain(value);
    }
    expect(await (await select('vehicleType')).isDisabled()).toBe(false);
    expect(await (await select('year')).isDisabled()).toBe(false);
    expect(await (await input('plate')).isDisabled()).toBe(false);
  });

  it('CA-UI-04 — DNI 45123456 → Tomás (17 años): "El cliente debe ser mayor de 18 años" y Vehículo y Plan deshabilitados', async () => {
    await searchCustomer('DNI', '45123456');
    await respond('/api/customers?documentType=DNI&documentNumber=45123456', TOMAS);

    const alert = (fixture.nativeElement as HTMLElement).querySelector(
      '.customer-block [role="alert"]',
    );
    expect(alert?.textContent).toContain('El cliente debe ser mayor de 18 años');
    const disabled = [
      ...(await blockControlsDisabled('.vehicle-block')),
      ...(await blockControlsDisabled('.plan-block')),
    ];
    expect(disabled).toHaveLength(9);
    expect(disabled.every((d) => d)).toBe(true);
  });

  it('CA-UI-05 — (a) cambiar el año a 2017 vacía Marca, Modelo, Versión y Suma; Tipo, Tipo de uso y Patente se conservan; se piden las marcas con year=2017', async () => {
    await findLucia();
    await chooseVehicle('Polo');
    await choose('usageType', 'Particular');
    await (await input('plate')).setValue('ABC123');
    expect(await (await input('insuredAmount')).getValue()).toBe('16.800.000');

    await choose('year', '2017');
    await respond('/api/catalog/brands?vehicleType=AUTO&year=2017', AUTO_BRANDS);

    expect(await (await select('brandId')).getValueText()).toBe('');
    expect(await (await select('modelId')).getValueText()).toBe('');
    expect(await (await select('versionId')).getValueText()).toBe('');
    expect(await (await input('insuredAmount')).getValue()).toBe('');
    const c = fixture.componentInstance.form.controls;
    expect([c.brandId.value, c.modelId.value, c.versionId.value, c.insuredAmount.value]).toEqual([
      null,
      null,
      null,
      null,
    ]);
    expect(await (await select('vehicleType')).getValueText()).toBe('Auto');
    expect(await (await select('usageType')).getValueText()).toBe('Particular');
    expect(await (await input('plate')).getValue()).toBe('ABC123');
    expect(await (await select('year')).getValueText()).toBe('2017');
  });

  it('CA-UI-05 — (b) cambiar el tipo a MOTO vacía Marca, Modelo, Versión, Tipo de uso y Suma; Año y Patente se conservan; se piden los usos con vehicleType=MOTO', async () => {
    await findLucia();
    await chooseVehicle('Polo');
    await choose('usageType', 'Particular');
    await (await input('plate')).setValue('ABC123');

    await choose('vehicleType', 'Moto');
    await respond('/api/catalog/usage-types?vehicleType=MOTO', MOTO_USAGE_TYPES);
    await respond('/api/catalog/brands?vehicleType=MOTO&year=2018', [
      { id: 4, name: 'Honda' },
      { id: 6, name: 'Motomel' },
      { id: 5, name: 'Yamaha' },
    ]);

    expect(await (await select('brandId')).getValueText()).toBe('');
    expect(await (await select('modelId')).getValueText()).toBe('');
    expect(await (await select('versionId')).getValueText()).toBe('');
    expect(await (await select('usageType')).getValueText()).toBe('');
    expect(await (await input('insuredAmount')).getValue()).toBe('');
    const c = fixture.componentInstance.form.controls;
    expect([
      c.brandId.value,
      c.modelId.value,
      c.versionId.value,
      c.usageType.value,
      c.insuredAmount.value,
    ]).toEqual([null, null, null, null, null]);
    expect(await (await select('year')).getValueText()).toBe('2018');
    expect(await (await input('plate')).getValue()).toBe('ABC123');
  });

  it('CA-UI-06 — Gol Base 2018: "Mínimo $ 8.640.000 · Máximo $ 12.960.000" y suma 10.800.000; con 13.000.000, error de rango y Cotizar deshabilitado', async () => {
    await fillIn1();

    const amountField = await field('Suma asegurada');
    expect(await amountField.getTextHints()).toEqual(['Mínimo $ 8.640.000 · Máximo $ 12.960.000']);
    expect(await (await input('insuredAmount')).getValue()).toBe('10.800.000');
    expect(fixture.componentInstance.form.controls.insuredAmount.value).toBe(10800000);
    expect(await (await button('Cotizar')).isDisabled()).toBe(false);

    await (await input('insuredAmount')).setValue('13.000.000');

    expect(fixture.componentInstance.form.controls.insuredAmount.value).toBe(13000000);
    expect(await amountField.getTextErrors()).toEqual([
      'La suma asegurada debe estar entre $ 8.640.000 y $ 12.960.000',
    ]);
    expect(await (await button('Cotizar')).isDisabled()).toBe(true);
  });

  it('CA-UI-07 — (a) vacío: Cotizar deshabilitado y sin Guardar; (b) con IN-1, Cotizar habilitado; (c) el desglose del manual 7.7 y Guardar visible; (d) cambiar la patente borra el resultado', async () => {
    // (a)
    expect(await (await button('Cotizar')).isDisabled()).toBe(true);
    expect(await buttonExists('Guardar cotización')).toBe(false);

    // (b)
    await fillIn1();
    expect(await (await button('Cotizar')).isDisabled()).toBe(false);

    // (c)
    const body = await calculateIn1();
    expect(body).toEqual(IN1);
    expect(breakdownRows()).toEqual([
      ['Base del plan', '$ 10.800.000 × 0,25 %', '$ 27.000,00'],
      ['× factor geográfico', '× 1,20', '$ 32.400,00'],
      ['× factor de uso', '× 1,00', '$ 32.400,00'],
      ['× factor de antigüedad', '× 1,10', '$ 35.640,00'],
      ['× factor de edad', '× 1,30', '$ 46.332,00 prima mensual'],
      ['Impuestos', '$ 46.332,00 × 21 %', '$ 9.729,72'],
      ['Total mensual', '', '$ 56.061,72'],
    ]);
    expect(await buttonExists('Guardar cotización')).toBe(true);

    // (d)
    await (await input('plate')).setValue('ABC124');
    expect(breakdownRows()).toEqual([]);
    expect((fixture.nativeElement as HTMLElement).querySelector('app-quote-breakdown')).toBeNull();
    expect(await buttonExists('Guardar cotización')).toBe(false);
  });

  it('CA-UI-08 — Guardar manda el mismo cuerpo que Cotizar, avisa "Cotización COT-2026-000001 guardada" y navega a /quotes/COT-2026-000001', async () => {
    await fillIn1();
    const calculateBody = await calculateIn1();

    await (await button('Guardar cotización')).click();
    const req = httpMock.expectOne({ method: 'POST', url: '/api/quotes' });
    expect(req.request.body).toEqual(calculateBody);
    req.flush(IN1_QUOTE_DETAIL, { status: 201, statusText: 'Created' });
    await fixture.whenStable();

    const snackBar =
      await TestbedHarnessEnvironment.documentRootLoader(fixture).getHarness(MatSnackBarHarness);
    expect(await snackBar.getMessage()).toBe('Cotización COT-2026-000001 guardada');
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/quotes/COT-2026-000001'));
  });

  it('CA-UI-13 — "abc123" queda como ABC123; con "ab1" y al salir: "La patente debe tener el formato ABC123"', async () => {
    await findLucia();
    const plate = await input('plate');
    const plateElement = await plate.host();

    await plateElement.sendKeys('abc123');
    expect(fixture.componentInstance.form.controls.plate.value).toBe('ABC123');
    expect(await plate.getValue()).toBe('ABC123');

    await plateElement.clear();
    await plateElement.sendKeys('ab1');
    await plate.blur();
    expect(fixture.componentInstance.form.controls.plate.value).toBe('AB1');
    expect(await (await field('Patente')).getTextErrors()).toEqual([
      'La patente debe tener el formato ABC123',
    ]);
  });

  it('CA-UI-14 — entrar a Patente y salir sin escribir: "Completá este campo"', async () => {
    await findLucia();
    const plate = await input('plate');
    expect(await (await field('Patente')).getTextErrors()).toEqual([]);

    await plate.focus();
    await plate.blur();

    expect(await (await field('Patente')).getTextErrors()).toEqual(['Completá este campo']);
  });

  it('CA-UI-15 — (a) CUIT 30-71234567-2 → Buscar: "El número de documento no es válido" y ninguna petición', async () => {
    await searchCustomer('CUIT', '30-71234567-2');

    expect(await (await field('Número')).getTextErrors()).toEqual([
      'El número de documento no es válido',
    ]);
    httpMock.expectNone((req) => req.url === '/api/customers');
  });

  it('CA-UI-15 — (b) DNI 30123456 → Buscar: una petición GET /api/customers?documentType=DNI&documentNumber=30123456', async () => {
    await searchCustomer('DNI', '30123456');

    const requests = httpMock.match((req) => req.url === '/api/customers');
    expect(requests).toHaveLength(1);
    expect(requests[0].request.method).toBe('GET');
    expect(requests[0].request.urlWithParams).toBe(
      '/api/customers?documentType=DNI&documentNumber=30123456',
    );
    requests[0].flush(LUCIA);
  });

  // ---- Otros comportamientos de 04-frontend §4.2 y §6 ----

  it('Enter en el número también busca el cliente', async () => {
    await choose('documentType', 'DNI');
    const number = await input('documentNumber');
    await number.setValue('30123456');
    await (await number.host()).dispatchEvent('keydown', { key: 'Enter' });

    await respond('/api/customers?documentType=DNI&documentNumber=30123456', LUCIA);
    expect(text()).toContain('Fernández');
  });

  it('buscar de nuevo el cliente borra el resultado y Guardar desaparece, aunque no cambie ningún campo', async () => {
    await fillIn1();
    await calculateIn1();
    expect(await buttonExists('Guardar cotización')).toBe(true);

    await (await button('Buscar')).click();

    expect(breakdownRows()).toEqual([]);
    expect(await buttonExists('Guardar cotización')).toBe(false);
    await respond('/api/customers?documentType=DNI&documentNumber=30123456', LUCIA);
    expect(await buttonExists('Guardar cotización')).toBe(false);
    expect(await (await button('Cotizar')).isDisabled()).toBe(false);
  });

  it('buscar de nuevo también borra el app-alert del error de negocio', async () => {
    await fillIn1();
    await (await button('Cotizar')).click();
    httpMock
      .expectOne('/api/quotes/calculate')
      .flush(apiError('CUSTOMER_UNDERAGE', 'El cliente debe ser mayor de 18 años'), {
        status: 422,
        statusText: 'Unprocessable Entity',
      });
    await fixture.whenStable();
    expect(text()).toContain('El cliente debe ser mayor de 18 años');

    await (await button('Buscar')).click();

    expect(text()).not.toContain('El cliente debe ser mayor de 18 años');
    await respond('/api/customers?documentType=DNI&documentNumber=30123456', LUCIA);
  });

  it('cambiar el número de documento borra el cliente y vuelve a deshabilitar los bloques 2 y 3', async () => {
    await findLucia();
    expect(await (await select('vehicleType')).isDisabled()).toBe(false);

    await (await input('documentNumber')).setValue('30123457');

    expect((fixture.nativeElement as HTMLElement).querySelector('app-customer-data')).toBeNull();
    expect(await (await select('vehicleType')).isDisabled()).toBe(true);
  });

  it('422 NO_VALUATION: se ve el mensaje y la suma asegurada y Cotizar quedan deshabilitados (S6)', async () => {
    await findLucia();
    await choose('vehicleType', 'Auto');
    await respond('/api/catalog/usage-types?vehicleType=AUTO', AUTO_USAGE_TYPES);
    await choose('year', '2020');
    await respond('/api/catalog/brands?vehicleType=AUTO&year=2020', AUTO_BRANDS);
    await choose('brandId', 'Toyota');
    await respond('/api/catalog/models?vehicleType=AUTO&year=2020&brandId=1', [
      { id: 1, name: 'Etios' },
    ]);
    await choose('modelId', 'Etios');
    await respond('/api/catalog/versions?modelId=1', [
      { id: 1, name: 'Base' },
      { id: 2, name: 'Full' },
      { id: 901, name: 'XLS (sin valuación)' },
    ]);
    await choose('versionId', 'XLS (sin valuación)');
    await respondError(
      '/api/valuations?versionId=901&year=2020',
      422,
      apiError('NO_VALUATION', 'No hay valuación disponible para este vehículo'),
    );
    await choose('usageType', 'Particular');
    await (await input('plate')).setValue('ABC123');
    await choose('planCode', /^Terceros completo/);

    expect(text()).toContain('No hay valuación disponible para este vehículo');
    expect(await (await input('insuredAmount')).isDisabled()).toBe(true);
    expect(await (await button('Cotizar')).isDisabled()).toBe(true);
  });

  it('VALIDATION_ERROR: cada fields[i] se muestra debajo de su campo', async () => {
    await fillIn1();
    await (await button('Cotizar')).click();
    httpMock.expectOne('/api/quotes/calculate').flush(
      apiError('VALIDATION_ERROR', 'Hay datos inválidos', [
        {
          field: 'plate',
          code: 'INVALID_PLATE',
          message: 'La patente debe tener el formato ABC123',
        },
      ]),
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();

    expect(await (await field('Patente')).getTextErrors()).toEqual([
      'La patente debe tener el formato ABC123',
    ]);
    expect(await (await button('Cotizar')).isDisabled()).toBe(true);
  });

  it('error de negocio al cotizar: su message se ve en un app-alert y no hay resultado', async () => {
    await fillIn1();
    await (await button('Cotizar')).click();
    httpMock
      .expectOne('/api/quotes/calculate')
      .flush(apiError('CUSTOMER_UNDERAGE', 'El cliente debe ser mayor de 18 años'), {
        status: 422,
        statusText: 'Unprocessable Entity',
      });
    await fixture.whenStable();

    const alerts = Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('app-alert .app-alert-message'),
    ).map((a) => a.textContent?.trim());
    expect(alerts).toContain('El cliente debe ser mayor de 18 años');
    expect(await buttonExists('Guardar cotización')).toBe(false);
  });

  it('el plan elegido muestra solo el nombre y las opciones muestran la descripción', async () => {
    await findLucia();
    const plan = await select('planCode');
    await plan.open();
    const options = await plan.getOptions();
    expect(await options[1].getText()).toContain('Terceros completo');
    expect(await options[1].getText()).toContain(
      'RC + robo e incendio totales y parciales + destrucción total + granizo + cristales',
    );
    await options[1].click();
    expect(await plan.getValueText()).toBe('Terceros completo');
  });
});
