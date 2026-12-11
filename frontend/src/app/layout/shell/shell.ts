import { Component, computed, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatToolbar } from '@angular/material/toolbar';
import { Router, RouterLink, RouterOutlet } from '@angular/router';

import { AuthStore } from '../../core/auth/auth.store';
import { APP_TITLE } from '../../shared/app-title';

/** Encabezado con el nombre del productor y "Salir" (04-frontend §1 y §3). */
@Component({
  selector: 'app-shell',
  imports: [MatButton, MatToolbar, RouterLink, RouterOutlet],
  template: `
    <mat-toolbar class="shell-toolbar">
      <a class="shell-title" routerLink="/quotes">{{ appTitle }}</a>
      <span class="shell-spacer"></span>
      <span class="shell-producer">{{ producerName() }}</span>
      <button matButton type="button" (click)="logout()">Salir</button>
    </mat-toolbar>
    <main>
      <router-outlet />
    </main>
  `,
  styles: `
    .shell-toolbar {
      gap: 16px;
    }
    .shell-title {
      color: inherit;
      text-decoration: none;
    }
    .shell-spacer {
      flex: 1;
    }
    .shell-producer {
      font: var(--mat-sys-body-large);
    }
  `,
})
export class Shell {
  private readonly authStore = inject(AuthStore);
  private readonly router = inject(Router);

  protected readonly appTitle = APP_TITLE;
  protected readonly producerName = computed(() => this.authStore.producer()?.fullName ?? '');

  logout(): void {
    this.authStore.clear();
    void this.router.navigateByUrl('/login');
  }
}
