import { HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { RouterTestingHarness } from '@angular/router/testing';

import { IN1_POLICY, apiError, dataValue } from '../../../../testing/api-fixtures';
import { componentTestProviders } from '../../../../testing/test-providers';
import { PolicyDetail } from './policy-detail';

@Component({ template: '' })
class Stub {}

describe('PolicyDetail', () => {
  let httpMock: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    TestBed.configureTestingModule({
      providers: componentTestProviders([
        { path: 'policies/:number', component: PolicyDetail },
        { path: 'quotes/:number', component: Stub },
      ]),
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
  });

  function text(): string {
    return (harness.fixture.nativeElement as HTMLElement).textContent?.replace(/\s+/g, ' ') ?? '';
  }

  it('muestra número, estado, fechas, cotización de origen, bloques e importes', async () => {
    void harness.navigateByUrl('/policies/POL-2026-000001');
    await vi.waitFor(() =>
      httpMock.expectOne({ method: 'GET', url: '/api/policies/POL-2026-000001' }).flush(IN1_POLICY),
    );
    await harness.fixture.whenStable();

    const t = text();
    expect(t).toContain('Póliza POL-2026-000001');
    expect(t).toContain('Activa');
    const root = harness.fixture.nativeElement as HTMLElement;
    expect(dataValue(root, 'Fecha de inicio')).toBe('20/11/2026');
    expect(dataValue(root, 'Fecha de fin')).toBe('20/11/2027');
    expect(dataValue(root, 'Nombre')).toBe('Lucía');
    expect(dataValue(root, 'Marca')).toBe('Volkswagen');
    expect(dataValue(root, 'Plan')).toContain('Terceros completo');
    expect(dataValue(root, 'Suma asegurada')).toBe('$ 10.800.000');
    expect(dataValue(root, 'Prima mensual')).toBe('$ 46.332,00');
    expect(dataValue(root, 'Impuestos')).toBe('$ 9.729,72');
    expect(dataValue(root, 'Total mensual')).toBe('$ 56.061,72');
    const link = (harness.fixture.nativeElement as HTMLElement).querySelector('.quote-link');
    expect(link?.textContent?.trim()).toBe('COT-2026-000001');
    expect(link?.getAttribute('href')).toBe('/quotes/COT-2026-000001');
  });

  it('404: "Póliza no encontrada"', async () => {
    void harness.navigateByUrl('/policies/POL-2026-999999');
    await vi.waitFor(() =>
      httpMock
        .expectOne('/api/policies/POL-2026-999999')
        .flush(apiError('POLICY_NOT_FOUND', 'Póliza no encontrada'), {
          status: 404,
          statusText: 'Not Found',
        }),
    );
    await harness.fixture.whenStable();

    expect(text()).toContain('Póliza no encontrada');
  });
});
