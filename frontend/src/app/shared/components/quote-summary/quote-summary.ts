import { Component, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';

import { CustomerResponse, QuotePlan, QuoteVehicle } from '../../../core/api/api.models';
import { VEHICLE_TYPE_LABELS } from '../../labels';
import { ArsPipe } from '../../pipes/ars.pipe';
import { CustomerData } from './customer-data';

/** Bloques de solo lectura que comparten la cotización y la póliza: cliente, vehículo, plan y suma asegurada. */
@Component({
  selector: 'app-quote-summary',
  imports: [MatCardModule, ArsPipe, CustomerData],
  template: `
    <mat-card appearance="outlined">
      <mat-card-header><mat-card-title>Cliente</mat-card-title></mat-card-header>
      <mat-card-content><app-customer-data [customer]="customer()" /></mat-card-content>
    </mat-card>

    @let v = vehicle();
    <mat-card appearance="outlined">
      <mat-card-header><mat-card-title>Vehículo</mat-card-title></mat-card-header>
      <mat-card-content>
        <dl class="data-list">
          <div>
            <dt>Tipo de vehículo</dt>
            <dd>{{ vehicleTypeLabels[v.vehicleType] }}</dd>
          </div>
          <div>
            <dt>Año de fabricación</dt>
            <dd>{{ v.year }}</dd>
          </div>
          <div>
            <dt>Marca</dt>
            <dd>{{ v.brand.name }}</dd>
          </div>
          <div>
            <dt>Modelo</dt>
            <dd>{{ v.model.name }}</dd>
          </div>
          <div>
            <dt>Versión</dt>
            <dd>{{ v.version.name }}</dd>
          </div>
          <div>
            <dt>Tipo de uso</dt>
            <dd>{{ v.usageType.name }}</dd>
          </div>
          <div>
            <dt>Patente</dt>
            <dd>{{ v.plate }}</dd>
          </div>
        </dl>
      </mat-card-content>
    </mat-card>

    <mat-card appearance="outlined">
      <mat-card-header><mat-card-title>Plan y suma asegurada</mat-card-title></mat-card-header>
      <mat-card-content>
        <dl class="data-list">
          <div>
            <dt>Plan</dt>
            <dd>
              {{ plan().name }}<span class="plan-description">{{ plan().description }}</span>
            </dd>
          </div>
          <div>
            <dt>Suma asegurada</dt>
            <dd>{{ insuredAmount() | ars: 'auto' }}</dd>
          </div>
        </dl>
      </mat-card-content>
    </mat-card>
  `,
  styles: `
    :host {
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
    .plan-description {
      display: block;
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class QuoteSummary {
  readonly customer = input.required<CustomerResponse>();
  readonly vehicle = input.required<QuoteVehicle>();
  readonly plan = input.required<QuotePlan>();
  readonly insuredAmount = input.required<number>();
  protected readonly vehicleTypeLabels = VEHICLE_TYPE_LABELS;
}
