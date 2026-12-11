import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Router } from '@angular/router';

import { ApiError } from '../../core/api/api.models';
import { AuthApi } from '../../core/api/auth.api';
import { AuthStore } from '../../core/auth/auth.store';
import { isHandledGlobally } from '../../core/errors/api-error';
import { APP_TITLE } from '../../shared/app-title';
import { Alert } from '../../shared/components/alert/alert';
import { fieldErrorMessage } from '../../shared/validators/field-error';

/** Ingreso (04-frontend §4.1, manual 5.1). */
@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, MatButton, MatCardModule, MatFormFieldModule, MatInput, Alert],
  template: `
    <div class="login-page">
      <mat-card appearance="outlined" class="login-card">
        <mat-card-header>
          <mat-card-title>{{ appTitle }}</mat-card-title>
        </mat-card-header>
        <mat-card-content>
          <form [formGroup]="form" (ngSubmit)="submit()" class="login-form">
            <mat-form-field appearance="outline">
              <mat-label>Email</mat-label>
              <input matInput type="email" formControlName="email" autocomplete="username" />
              <mat-error>{{ errorOf(form.controls.email) }}</mat-error>
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Contraseña</mat-label>
              <input
                matInput
                type="password"
                formControlName="password"
                autocomplete="current-password"
              />
              <mat-error>{{ errorOf(form.controls.password) }}</mat-error>
            </mat-form-field>

            @if (error(); as message) {
              <app-alert [message]="message" />
            }

            <button matButton="filled" type="submit" [disabled]="!canSubmit()">Ingresar</button>
          </form>
        </mat-card-content>
      </mat-card>
    </div>
  `,
  styles: `
    .login-page {
      display: flex;
      justify-content: center;
      padding: 64px 16px;
    }
    .login-card {
      width: 100%;
      max-width: 400px;
    }
    .login-form {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }
  `,
})
export class Login {
  private readonly authApi = inject(AuthApi);
  private readonly authStore = inject(AuthStore);
  private readonly router = inject(Router);

  protected readonly appTitle = APP_TITLE;

  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  private readonly status = toSignal(this.form.statusChanges, { initialValue: this.form.status });
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly canSubmit = computed(() => this.status() === 'VALID' && !this.submitting());

  protected readonly errorOf = (control: FormControl): string | null =>
    fieldErrorMessage(control.errors);

  submit(): void {
    if (!this.canSubmit()) {
      return;
    }
    this.error.set(null);
    this.submitting.set(true);
    this.authApi.login(this.form.getRawValue()).subscribe({
      next: (response) => {
        this.authStore.save(response);
        void this.router.navigateByUrl('/quotes');
      },
      error: (error: ApiError) => {
        this.submitting.set(false);
        if (!isHandledGlobally(error)) {
          this.error.set(error.message);
        }
      },
    });
  }
}
