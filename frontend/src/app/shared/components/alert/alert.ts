import { Component, input } from '@angular/core';
import { MatIcon } from '@angular/material/icon';

/** Error de negocio en pantalla (04-frontend §2): bloque con `role="alert"` e ícono `error`. */
@Component({
  selector: 'app-alert',
  imports: [MatIcon],
  template: `
    <mat-icon aria-hidden="true">error</mat-icon>
    <span class="app-alert-message">{{ message() }}</span>
  `,
  styles: `
    :host {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px 16px;
      border-radius: var(--mat-sys-corner-small);
      background-color: var(--mat-sys-error-container);
      color: var(--mat-sys-on-error-container);
      font: var(--mat-sys-body-medium);
    }
  `,
  host: { role: 'alert' },
})
export class Alert {
  readonly message = input.required<string>();
}
