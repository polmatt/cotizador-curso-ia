import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';

import { ApiError, PolicyDetail as PolicyDetailResponse } from '../../../core/api/api.models';
import { PolicyApi } from '../../../core/api/policy.api';
import { isHandledGlobally } from '../../../core/errors/api-error';
import { Alert } from '../../../shared/components/alert/alert';
import { QuoteSummary } from '../../../shared/components/quote-summary/quote-summary';
import { StatusChip } from '../../../shared/components/status-chip/status-chip';
import { ArsPipe } from '../../../shared/pipes/ars.pipe';

/** Detalle de póliza (04-frontend §4.4, manual 5.4). */
@Component({
  selector: 'app-policy-detail',
  imports: [DatePipe, MatCardModule, RouterLink, Alert, ArsPipe, QuoteSummary, StatusChip],
  template: `
    <section class="page">
      @if (error(); as message) {
        <app-alert [message]="message" />
      }

      @if (policy(); as p) {
        <header class="page-header">
          <div class="title">
            <h1>Póliza {{ p.number }}</h1>
            <app-status-chip [status]="p.status" kind="policy" />
          </div>
        </header>

        <dl class="data-list">
          <div>
            <dt>Fecha de inicio</dt>
            <dd>{{ p.startDate | date: 'dd/MM/yyyy' }}</dd>
          </div>
          <div>
            <dt>Fecha de fin</dt>
            <dd>{{ p.endDate | date: 'dd/MM/yyyy' }}</dd>
          </div>
          <div>
            <dt>Cotización de origen</dt>
            <dd>
              <a class="quote-link" [routerLink]="['/quotes', p.quoteNumber]">{{
                p.quoteNumber
              }}</a>
            </dd>
          </div>
        </dl>

        <app-quote-summary
          [customer]="p.customer"
          [vehicle]="p.vehicle"
          [plan]="p.plan"
          [insuredAmount]="p.insuredAmount"
        />

        <mat-card appearance="outlined">
          <mat-card-header><mat-card-title>Precio</mat-card-title></mat-card-header>
          <mat-card-content>
            <dl class="data-list amounts">
              <div>
                <dt>Prima mensual</dt>
                <dd>{{ p.monthlyPremium | ars }}</dd>
              </div>
              <div>
                <dt>Impuestos</dt>
                <dd>{{ p.taxAmount | ars }}</dd>
              </div>
              <div>
                <dt>Total mensual</dt>
                <dd>
                  <strong>{{ p.totalAmount | ars }}</strong>
                </dd>
              </div>
            </dl>
          </mat-card-content>
        </mat-card>
      }
    </section>
  `,
  styles: `
    .title {
      display: flex;
      align-items: center;
      gap: 16px;
    }
  `,
})
export class PolicyDetail {
  private readonly policyApi = inject(PolicyApi);

  protected readonly policy = signal<PolicyDetailResponse | null>(null);
  protected readonly error = signal<string | null>(null);
  private loading?: Subscription;

  constructor() {
    inject(ActivatedRoute)
      .paramMap.pipe(takeUntilDestroyed())
      .subscribe((params) => this.load(params.get('number') ?? ''));
  }

  private load(number: string): void {
    this.loading?.unsubscribe();
    this.policy.set(null);
    this.error.set(null);
    this.loading = this.policyApi.get(number).subscribe({
      next: (policy) => this.policy.set(policy),
      error: (error: ApiError) => {
        if (!isHandledGlobally(error)) {
          this.error.set(error.message);
        }
      },
    });
  }
}
