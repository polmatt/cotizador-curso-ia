import { DatePipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';

import { ApiError, QuoteDetail as QuoteDetailResponse } from '../../../core/api/api.models';
import { QuoteApi } from '../../../core/api/quote.api';
import { isHandledGlobally } from '../../../core/errors/api-error';
import { Alert } from '../../../shared/components/alert/alert';
import { QuoteBreakdown } from '../../../shared/components/quote-summary/quote-breakdown';
import { QuoteSummary } from '../../../shared/components/quote-summary/quote-summary';
import { StatusChip } from '../../../shared/components/status-chip/status-chip';
import {
  EmitPolicyDialog,
  EmitPolicyDialogData,
  EmitPolicyDialogResult,
} from '../emit-policy-dialog/emit-policy-dialog';

/** Detalle de cotización (04-frontend §4.3, manual 5.3). */
@Component({
  selector: 'app-quote-detail',
  imports: [
    DatePipe,
    MatButton,
    MatCardModule,
    RouterLink,
    Alert,
    QuoteBreakdown,
    QuoteSummary,
    StatusChip,
  ],
  template: `
    <section class="page">
      @if (error(); as message) {
        <app-alert [message]="message" />
        <a routerLink="/quotes" class="back-link">Mis cotizaciones</a>
      }

      @if (quote(); as q) {
        <header class="page-header">
          <div class="title">
            <h1>Cotización {{ q.number }}</h1>
            <app-status-chip [status]="q.status" />
          </div>
          <button
            matButton="filled"
            type="button"
            [disabled]="!canEmit()"
            (click)="openEmitDialog()"
          >
            Emitir póliza
          </button>
        </header>

        <dl class="data-list">
          <div>
            <dt>Fecha de creación</dt>
            <dd>{{ q.createdAt | date: 'dd/MM/yyyy' : '-0300' }}</dd>
          </div>
          <div>
            <dt>Fecha de vencimiento</dt>
            <dd>{{ q.expiresAt | date: 'dd/MM/yyyy' }}</dd>
          </div>
        </dl>

        @if (q.status === 'EMITTED' && q.policyNumber) {
          <p class="policy">
            Póliza
            <a class="policy-link" [routerLink]="['/policies', q.policyNumber]">{{
              q.policyNumber
            }}</a>
          </p>
        }

        <app-quote-summary
          [customer]="q.customer"
          [vehicle]="q.vehicle"
          [plan]="q.plan"
          [insuredAmount]="q.insuredAmount"
        />

        <mat-card appearance="outlined">
          <mat-card-header><mat-card-title>Desglose</mat-card-title></mat-card-header>
          <mat-card-content><app-quote-breakdown [data]="q" /></mat-card-content>
        </mat-card>
      }
    </section>
  `,
  styles: `
    .policy {
      margin: 0;
      font: var(--mat-sys-body-large);
    }
    .title {
      display: flex;
      align-items: center;
      gap: 16px;
    }
  `,
})
export class QuoteDetail {
  private readonly quoteApi = inject(QuoteApi);
  private readonly dialog = inject(MatDialog);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly quote = signal<QuoteDetailResponse | null>(null);
  protected readonly error = signal<string | null>(null);
  /** Emitir póliza: solo con una cotización Calculada (E1). */
  protected readonly canEmit = computed(() => this.quote()?.status === 'CALCULATED');

  private number = '';
  private loading?: Subscription;

  constructor() {
    inject(ActivatedRoute)
      .paramMap.pipe(takeUntilDestroyed())
      .subscribe((params) => {
        this.number = params.get('number') ?? '';
        this.quote.set(null);
        this.load();
      });
  }

  load(): void {
    this.loading?.unsubscribe();
    this.error.set(null);
    this.loading = this.quoteApi
      .get(this.number)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (quote) => this.quote.set(quote),
        error: (error: ApiError) => {
          if (!isHandledGlobally(error)) {
            this.quote.set(null);
            this.error.set(error.message);
          }
        },
      });
  }

  openEmitDialog(): void {
    const quote = this.quote();
    if (!quote || !this.canEmit()) {
      return;
    }
    this.dialog
      .open<EmitPolicyDialog, EmitPolicyDialogData, EmitPolicyDialogResult>(EmitPolicyDialog, {
        data: { quoteNumber: quote.number },
        width: '420px',
      })
      .afterClosed()
      .subscribe((result) => {
        if (result === 'reload') {
          this.load();
        }
      });
  }
}
