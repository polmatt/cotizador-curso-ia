import { Component, computed, input } from '@angular/core';
import { MatChipsModule } from '@angular/material/chips';

import { PolicyStatus, QuoteStatus } from '../../../core/api/api.models';
import { POLICY_STATUS_LABELS, QUOTE_STATUS_LABELS, STATUS_CLASSES } from '../../labels';

/** Estado de una cotización o una póliza (04-frontend §7): `mat-chip` sin interacción. */
@Component({
  selector: 'app-status-chip',
  imports: [MatChipsModule],
  template: `
    <mat-chip-set>
      <mat-chip [class]="cssClass()" [disableRipple]="true">{{ label() }}</mat-chip>
    </mat-chip-set>
  `,
  styles: `
    :host {
      display: inline-block;
    }
  `,
})
export class StatusChip {
  readonly status = input.required<QuoteStatus | PolicyStatus>();
  readonly kind = input<'quote' | 'policy'>('quote');

  protected readonly label = computed(() =>
    this.kind() === 'policy'
      ? POLICY_STATUS_LABELS[this.status() as PolicyStatus]
      : QUOTE_STATUS_LABELS[this.status() as QuoteStatus],
  );
  protected readonly cssClass = computed(() => STATUS_CLASSES[this.status()]);
}
