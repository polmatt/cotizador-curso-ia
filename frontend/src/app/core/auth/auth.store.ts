import { Injectable, computed, signal } from '@angular/core';

import { LoginResponse, Producer } from '../api/api.models';

/** Clave de `localStorage` donde se guarda la sesión (04-frontend §3). */
export const SESSION_STORAGE_KEY = 'cotizador.session';

interface Session {
  token: string;
  expiresAt: string;
  producer: Producer;
}

function readStoredSession(): Session | null {
  try {
    const raw = localStorage.getItem(SESSION_STORAGE_KEY);
    if (!raw) {
      return null;
    }
    const session = JSON.parse(raw) as Partial<Session>;
    return session.token && session.expiresAt && session.producer ? (session as Session) : null;
  } catch {
    return null;
  }
}

/** Sesión del productor (04-frontend §3): `token`, `expiresAt` y `producer`, guardados en `localStorage`. */
@Injectable({ providedIn: 'root' })
export class AuthStore {
  private readonly session = signal<Session | null>(readStoredSession());

  readonly token = computed(() => this.session()?.token ?? null);
  readonly expiresAt = computed(() => this.session()?.expiresAt ?? null);
  readonly producer = computed(() => this.session()?.producer ?? null);

  /**
   * Hay token y no venció (04-frontend §3, P13). Es un método y no un `computed`: un `computed`
   * quedaría cacheado mientras la sesión no cambie y no se enteraría de que pasó la hora de
   * vencimiento con la pestaña abierta. Así, cada navegación compara con la hora actual.
   */
  isLoggedIn(): boolean {
    const session = this.session();
    return !!session?.token && Date.parse(session.expiresAt) > Date.now();
  }

  save(response: LoginResponse): void {
    const session: Session = {
      token: response.token,
      expiresAt: response.expiresAt,
      producer: response.producer,
    };
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
    this.session.set(session);
  }

  clear(): void {
    localStorage.removeItem(SESSION_STORAGE_KEY);
    this.session.set(null);
  }
}
