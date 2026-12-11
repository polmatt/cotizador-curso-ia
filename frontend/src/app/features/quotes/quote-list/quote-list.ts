import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatTableModule } from '@angular/material/table';
import { Router, RouterLink } from '@angular/router';

import { ApiError, QuoteListItem } from '../../../core/api/api.models';
import { QuoteApi } from '../../../core/api/quote.api';
import { isHandledGlobally } from '../../../core/errors/api-error';
import { Alert } from '../../../shared/components/alert/alert';
import { StatusChip } from '../../../shared/components/status-chip/status-chip';
import { NO_QUOTES_MESSAGE, VEHICLE_TYPE_LABELS } from '../../../shared/labels';
import { ArsPipe } from '../../../shared/pipes/ars.pipe';

/** Mis cotizaciones (04-frontend §4.5, manual 5.5). */
@Component({
  selector: 'app-quote-list',
  imports: [DatePipe, MatButton, MatTableModule, RouterLink, Alert, ArsPipe, StatusChip],
  template: `
    <section class="page">
      <header class="page-header">
        <h1>Mis cotizaciones</h1>
        <a matButton="filled" routerLink="/quotes/new">Nueva cotización</a>
      </header>

      @if (error(); as message) {
        <app-alert [message]="message" />
      }

      @if (quotes(); as rows) {
        @if (rows.length === 0) {
          <p class="empty">{{ noQuotesMessage }}</p>
        } @else {
          <table mat-table [dataSource]="rows" class="quote-table">
            <ng-container matColumnDef="number">
              <th mat-header-cell *matHeaderCellDef>Número</th>
              <td mat-cell *matCellDef="let q">{{ q.number }}</td>
            </ng-container>
            <ng-container matColumnDef="createdAt">
              <th mat-header-cell *matHeaderCellDef>Fecha</th>
              <td mat-cell *matCellDef="let q">{{ q.createdAt | date: 'dd/MM/yyyy' : '-0300' }}</td>
            </ng-container>
            <ng-container matColumnDef="customerName">
              <th mat-header-cell *matHeaderCellDef>Cliente</th>
              <td mat-cell *matCellDef="let q">{{ q.customerName }}</td>
            </ng-container>
            <ng-container matColumnDef="vehicle">
              <th mat-header-cell *matHeaderCellDef>Vehículo</th>
              <td mat-cell *matCellDef="let q">
                {{ vehicleText(q) }}
              </td>
            </ng-container>
            <ng-container matColumnDef="planName">
              <th mat-header-cell *matHeaderCellDef>Plan</th>
              <td mat-cell *matCellDef="let q">{{ q.planName }}</td>
            </ng-container>
            <ng-container matColumnDef="totalAmount">
              <th mat-header-cell *matHeaderCellDef>Total mensual</th>
              <td mat-cell *matCellDef="let q">{{ q.totalAmount | ars }}</td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Estado</th>
              <td mat-cell *matCellDef="let q"><app-status-chip [status]="q.status" /></td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr
              mat-row
              *matRowDef="let q; columns: columns"
              class="quote-row"
              tabindex="0"
              (click)="open(q)"
              (keydown.enter)="open(q)"
            ></tr>
          </table>
        }
      }
    </section>
  `,
  styles: `
    .quote-table {
      width: 100%;
    }
    .quote-row {
      cursor: pointer;
    }
    .quote-row:hover,
    .quote-row:focus-visible {
      background-color: var(--mat-sys-surface-container);
    }
    .empty {
      font: var(--mat-sys-body-large);
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class QuoteList {
  private readonly quoteApi = inject(QuoteApi);
  private readonly router = inject(Router);

  protected readonly columns = [
    'number',
    'createdAt',
    'customerName',
    'vehicle',
    'planName',
    'totalAmount',
    'status',
  ];
  protected readonly noQuotesMessage = NO_QUOTES_MESSAGE;
  protected readonly quotes = signal<QuoteListItem[] | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.quoteApi.list().subscribe({
      next: (quotes) => this.quotes.set(quotes),
      error: (error: ApiError) => {
        if (!isHandledGlobally(error)) {
          this.error.set(error.message);
        }
      },
    });
  }

  /** "Auto · Volkswagen Gol": tipo · marca modelo (04-frontend §4.5). */
  protected vehicleText(quote: QuoteListItem): string {
    return `${VEHICLE_TYPE_LABELS[quote.vehicleType]} · ${quote.brandName} ${quote.modelName}`;
  }

  open(quote: QuoteListItem): void {
    void this.router.navigate(['/quotes', quote.number]);
  }
}
