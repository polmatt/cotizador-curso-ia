import { HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatDatepickerInputHarness } from '@angular/material/datepicker/testing';
import { MatDialog, MatDialogRef } from '@angular/material/dialog';
import { MatDialogHarness } from '@angular/material/dialog/testing';
import { MatFormFieldHarness } from '@angular/material/form-field/testing';
import { MatSnackBarHarness } from '@angular/material/snack-bar/testing';
import { Router } from '@angular/router';

import { IN1_POLICY, apiError } from '../../../../testing/api-fixtures';
import { componentTestProviders } from '../../../../testing/test-providers';
import {
  EmitPolicyDialog,
  EmitPolicyDialogData,
  EmitPolicyDialogResult,
} from './emit-policy-dialog';

@Component({ template: '' })
class Host {}

const POLICY_URL = '/api/quotes/COT-2026-000001/policy';

describe('EmitPolicyDialog', () => {
  let fixture: ComponentFixture<Host>;
  let rootLoader: HarnessLoader;
  let httpMock: HttpTestingController;
  let dialogRef: MatDialogRef<EmitPolicyDialog, EmitPolicyDialogResult>;
  let closed: { done: boolean; result: EmitPolicyDialogResult | undefined };

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    TestBed.configureTestingModule({
      providers: componentTestProviders([{ path: 'policies/:number', component: Host }]),
    });
    httpMock = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Host);
    rootLoader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    dialogRef = TestBed.inject(MatDialog).open<
      EmitPolicyDialog,
      EmitPolicyDialogData,
      EmitPolicyDialogResult
    >(EmitPolicyDialog, { data: { quoteNumber: 'COT-2026-000001' }, width: '420px' });
    closed = { done: false, result: undefined };
    dialogRef.afterClosed().subscribe((result) => (closed = { done: true, result }));
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
  });

  async function confirmButton(dialog: MatDialogHarness): Promise<MatButtonHarness> {
    return dialog.getHarness(MatButtonHarness.with({ text: 'Confirmar' }));
  }

  it('CA-UI-10 — fecha por defecto 20/11/2026, mínimo 20/11/2026, máximo 20/12/2026; dos clics en Confirmar envían una sola petición', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    expect(await dialog.getTitleText()).toBe('Emitir póliza');

    const startDate = await dialog.getHarness(MatDatepickerInputHarness);
    expect(await startDate.getValue()).toBe('20/11/2026');
    expect(await startDate.getMin()).toBe('2026-11-20');
    expect(await startDate.getMax()).toBe('2026-12-20');

    const confirm = await confirmButton(dialog);
    await confirm.click();
    expect(await confirm.isDisabled()).toBe(true);
    await confirm.click();

    const requests = httpMock.match({ method: 'POST', url: POLICY_URL });
    expect(requests).toHaveLength(1);
    expect(requests[0].request.body).toEqual({ startDate: '2026-11-20' });
    expect(dialogRef.disableClose).toBe(true);
    requests[0].flush(IN1_POLICY, { status: 201, statusText: 'Created' });
  });

  it('CA-UI-11 — (a) 201 POL-2026-000001: aviso "Póliza POL-2026-000001 emitida correctamente" y navegación a /policies/POL-2026-000001', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    await (await confirmButton(dialog)).click();

    httpMock
      .expectOne({ method: 'POST', url: POLICY_URL })
      .flush(IN1_POLICY, { status: 201, statusText: 'Created' });

    const snackBar = await rootLoader.getHarness(MatSnackBarHarness);
    expect(await snackBar.getMessage()).toBe('Póliza POL-2026-000001 emitida correctamente');
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/policies/POL-2026-000001'));
    await vi.waitFor(() => expect(closed.done).toBe(true));
    expect(closed.result).toBeUndefined();
  });

  it('CA-UI-11 — (b) 409 QUOTE_ALREADY_EMITTED: el mensaje se ve dentro del diálogo y al cerrarlo devuelve "reload"', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    await (await confirmButton(dialog)).click();

    httpMock
      .expectOne({ method: 'POST', url: POLICY_URL })
      .flush(
        apiError(
          'QUOTE_ALREADY_EMITTED',
          'Esta cotización ya fue emitida (póliza POL-2026-000001)',
        ),
        { status: 409, statusText: 'Conflict' },
      );

    const alert = await dialog.getText();
    expect(alert).toContain('Esta cotización ya fue emitida (póliza POL-2026-000001)');

    await (await dialog.getHarness(MatButtonHarness.with({ text: 'Cancelar' }))).click();
    await vi.waitFor(() => expect(closed.done).toBe(true));
    expect(closed.result).toBe('reload');
  });

  it('422 QUOTE_EXPIRED: al cerrar con Escape también devuelve "reload"', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    await (await confirmButton(dialog)).click();
    httpMock
      .expectOne({ method: 'POST', url: POLICY_URL })
      .flush(apiError('QUOTE_EXPIRED', 'La cotización está vencida. Generá una nueva'), {
        status: 422,
        statusText: 'Unprocessable Entity',
      });
    expect(await dialog.getText()).toContain('La cotización está vencida. Generá una nueva');

    await dialog.close();
    await vi.waitFor(() => expect(closed.done).toBe(true));
    expect(closed.result).toBe('reload');
  });

  it('422 INVALID_START_DATE: muestra el mensaje, vuelve a habilitar Confirmar y cerrar no recarga', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    const confirm = await confirmButton(dialog);
    await confirm.click();
    httpMock
      .expectOne({ method: 'POST', url: POLICY_URL })
      .flush(
        apiError(
          'INVALID_START_DATE',
          'La fecha de inicio debe estar entre hoy y los próximos 30 días',
        ),
        { status: 422, statusText: 'Unprocessable Entity' },
      );

    expect(await dialog.getText()).toContain(
      'La fecha de inicio debe estar entre hoy y los próximos 30 días',
    );
    expect(await confirm.isDisabled()).toBe(false);
    expect(dialogRef.disableClose).toBe(false);

    await (await dialog.getHarness(MatButtonHarness.with({ text: 'Cancelar' }))).click();
    await vi.waitFor(() => expect(closed.done).toBe(true));
    expect(closed.result).toBeUndefined();
  });

  it('fecha escrita fuera del rango: muestra el mensaje de E4 y no bloquea el envío (04-frontend §6)', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    const startDate = await dialog.getHarness(MatDatepickerInputHarness);
    const startField = await dialog.getHarness(MatFormFieldHarness);

    await startDate.setValue('21/12/2026');
    await startDate.blur();
    expect(await startField.getTextErrors()).toEqual([
      'La fecha de inicio debe estar entre hoy y los próximos 30 días',
    ]);

    await startDate.setValue('19/11/2026');
    await startDate.blur();
    expect(await startField.getTextErrors()).toEqual([
      'La fecha de inicio debe estar entre hoy y los próximos 30 días',
    ]);

    await (await confirmButton(dialog)).click();
    const req = httpMock.expectOne({ method: 'POST', url: POLICY_URL });
    expect(req.request.body).toEqual({ startDate: '2026-11-19' });
    req.flush(
      apiError(
        'INVALID_START_DATE',
        'La fecha de inicio debe estar entre hoy y los próximos 30 días',
      ),
      { status: 422, statusText: 'Unprocessable Entity' },
    );
  });

  it('envía la fecha elegida como yyyy-MM-dd', async () => {
    const dialog = await rootLoader.getHarness(MatDialogHarness);
    await (await dialog.getHarness(MatDatepickerInputHarness)).setValue('20/12/2026');
    await (await confirmButton(dialog)).click();

    const req = httpMock.expectOne({ method: 'POST', url: POLICY_URL });
    expect(req.request.body).toEqual({ startDate: '2026-12-20' });
    req.flush(IN1_POLICY, { status: 201, statusText: 'Created' });
  });
});
