import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialogActions,
  MatDialogContent,
  MatDialogRef,
  MatDialogTitle,
} from '@angular/material/dialog';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { addDays, format, startOfDay } from 'date-fns';

import { ApiError } from '../../../core/api/api.models';
import { PolicyApi } from '../../../core/api/policy.api';
import { isHandledGlobally } from '../../../core/errors/api-error';
import { Alert } from '../../../shared/components/alert/alert';
import {
  INVALID_START_DATE_MESSAGE,
  SNACKBAR_ACTION,
  SNACKBAR_DURATION_MS,
  policyEmittedMessage,
} from '../../../shared/labels';
import { fieldErrorMessage } from '../../../shared/validators/field-error';

export interface EmitPolicyDialogData {
  quoteNumber: string;
}

/** `'reload'`: el estado de la cotización cambió y el detalle se tiene que volver a pedir. */
export type EmitPolicyDialogResult = 'reload';

/** Errores tras los cuales, al cerrar el diálogo, se recarga el detalle (04-frontend §4.3). */
const RELOAD_CODES = ['QUOTE_EXPIRED', 'QUOTE_ALREADY_EMITTED'];

/** Días hacia adelante que puede elegirse la fecha de inicio (E4). */
const MAX_START_DAYS = 30;

/** Diálogo Emitir póliza (04-frontend §4.3, manual 5.3). */
@Component({
  selector: 'app-emit-policy-dialog',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatDatepickerModule,
    MatDialogActions,
    MatDialogContent,
    MatDialogTitle,
    MatFormFieldModule,
    MatInput,
    Alert,
  ],
  template: `
    <h2 mat-dialog-title>Emitir póliza</h2>
    <mat-dialog-content>
      <mat-form-field appearance="outline" class="start-date">
        <mat-label>Fecha de inicio</mat-label>
        <input
          matInput
          [matDatepicker]="picker"
          [formControl]="startDate"
          [min]="minDate"
          [max]="maxDate"
        />
        <mat-datepicker-toggle matIconSuffix [for]="picker" />
        <mat-datepicker #picker />
        <mat-error>{{ startDateError() }}</mat-error>
      </mat-form-field>

      @if (error(); as message) {
        <app-alert [message]="message" />
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button matButton="outlined" type="button" [disabled]="submitting()" (click)="cancel()">
        Cancelar
      </button>
      <button matButton="filled" type="button" [disabled]="submitting()" (click)="confirm()">
        Confirmar
      </button>
    </mat-dialog-actions>
  `,
  styles: `
    .start-date {
      width: 100%;
      margin-top: 8px;
    }
  `,
})
export class EmitPolicyDialog {
  private readonly data = inject<EmitPolicyDialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef =
    inject<MatDialogRef<EmitPolicyDialog, EmitPolicyDialogResult>>(MatDialogRef);
  private readonly policyApi = inject(PolicyApi);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  /** Hoy, hasta hoy + 30 días (E4). Por defecto, hoy. */
  protected readonly minDate = startOfDay(new Date());
  protected readonly maxDate = addDays(this.minDate, MAX_START_DAYS);
  protected readonly startDate = new FormControl<Date | null>(this.minDate, Validators.required);

  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  private reloadOnClose = false;

  constructor() {
    // Después de QUOTE_EXPIRED o QUOTE_ALREADY_EMITTED, cerrar con Esc o con el fondo también recarga.
    this.dialogRef.backdropClick().subscribe(() => this.closeAfterStateChange());
    this.dialogRef.keydownEvents().subscribe((event) => {
      if (event.key === 'Escape') {
        this.closeAfterStateChange();
      }
    });
  }

  /**
   * Fuera del `[min]`/`[max]` del datepicker: el texto de E4 (04-frontend §6). No bloquea el envío:
   * el backend también lo valida.
   */
  protected startDateError(): string | null {
    const errors = this.startDate.errors;
    if (errors && !errors['api'] && (errors['matDatepickerMin'] || errors['matDatepickerMax'])) {
      return INVALID_START_DATE_MESSAGE;
    }
    return fieldErrorMessage(errors);
  }

  confirm(): void {
    const date = this.startDate.value;
    if (this.submitting()) {
      return;
    }
    if (!date) {
      // Sin fecha válida: "Completá este campo". El rango (E4) lo valida el backend (INVALID_START_DATE).
      this.startDate.markAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.dialogRef.disableClose = true;
    this.policyApi
      .emit(this.data.quoteNumber, { startDate: format(date, 'yyyy-MM-dd') })
      .subscribe({
        next: (policy) => {
          this.dialogRef.close();
          this.snackBar.open(policyEmittedMessage(policy.number), SNACKBAR_ACTION, {
            duration: SNACKBAR_DURATION_MS,
          });
          void this.router.navigate(['/policies', policy.number]);
        },
        error: (error: ApiError) => {
          this.submitting.set(false);
          if (RELOAD_CODES.includes(error.code)) {
            this.reloadOnClose = true;
          }
          // Si el estado cambió, el diálogo sigue con disableClose y lo cierra closeAfterStateChange.
          this.dialogRef.disableClose = this.reloadOnClose;
          if (isHandledGlobally(error)) {
            return;
          }
          const fieldError = error.fields.find((field) => field.field === 'startDate');
          if (fieldError) {
            this.startDate.setErrors({ api: fieldError.message });
            this.startDate.markAsTouched();
          } else {
            this.error.set(error.message);
          }
        },
      });
  }

  cancel(): void {
    this.dialogRef.close(this.reloadOnClose ? 'reload' : undefined);
  }

  private closeAfterStateChange(): void {
    if (this.reloadOnClose && !this.submitting()) {
      this.dialogRef.close('reload');
    }
  }
}
