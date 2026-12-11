import { Component, input } from '@angular/core';

import { QuoteCalculation } from '../../../core/api/api.models';
import { BREAKDOWN_STEP_LABELS } from '../../labels';
import { ArsPipe } from '../../pipes/ars.pipe';
import { FactorPipe } from '../../pipes/factor.pipe';
import { RatePipe } from '../../pipes/rate.pipe';

export type BreakdownData = Pick<
  QuoteCalculation,
  'insuredAmount' | 'breakdown' | 'monthlyPremium' | 'taxRate' | 'taxAmount' | 'totalAmount'
>;

/**
 * Desglose del precio (manual 7.7, 04-frontend §4.2). Se arma solo con los valores de la respuesta:
 * el frontend no multiplica nada.
 */
@Component({
  selector: 'app-quote-breakdown',
  imports: [ArsPipe, FactorPipe, RatePipe],
  template: `
    @let d = data();
    <table class="breakdown-table">
      <thead>
        <tr>
          <th scope="col">Paso</th>
          <th scope="col">Cálculo</th>
          <th scope="col">Resultado</th>
        </tr>
      </thead>
      <tbody>
        @for (row of d.breakdown; track row.step; let last = $last) {
          <tr>
            <td>{{ labels[row.step] }}</td>
            <td>
              @if (row.step === 'PLAN_BASE') {
                {{ d.insuredAmount | ars: 'auto' }} × {{ row.operand | rate }}
              } @else {
                × {{ row.operand | factor }}
              }
            </td>
            <td>
              @if (last) {
                <strong>{{ d.monthlyPremium | ars }}</strong> prima mensual
              } @else {
                {{ row.amount | ars }}
              }
            </td>
          </tr>
        }
        <tr>
          <td>Impuestos</td>
          <td>{{ d.monthlyPremium | ars }} × {{ d.taxRate | rate }}</td>
          <td>{{ d.taxAmount | ars }}</td>
        </tr>
        <tr class="breakdown-total">
          <td><strong>Total mensual</strong></td>
          <td></td>
          <td>
            <strong>{{ d.totalAmount | ars }}</strong>
          </td>
        </tr>
      </tbody>
    </table>
  `,
  styles: `
    .breakdown-table {
      width: 100%;
      border-collapse: collapse;
    }
    th,
    td {
      padding: 8px 12px;
      text-align: left;
      border-bottom: 1px solid var(--mat-sys-outline-variant);
    }
    th:last-child,
    td:last-child {
      text-align: right;
    }
    th {
      font: var(--mat-sys-title-small);
    }
    .breakdown-total td {
      border-bottom: none;
    }
  `,
})
export class QuoteBreakdown {
  readonly data = input.required<BreakdownData>();
  protected readonly labels = BREAKDOWN_STEP_LABELS;
}
