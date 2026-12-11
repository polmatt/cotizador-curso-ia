import { TestBed } from '@angular/core/testing';

import { LOGIN_RESPONSE } from '../../../testing/api-fixtures';
import { AuthStore, SESSION_STORAGE_KEY } from './auth.store';

describe('AuthStore', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
  });

  afterEach(() => {
    vi.useRealTimers();
    localStorage.clear();
  });

  it('sin sesión guardada no está logueado', () => {
    const store = TestBed.inject(AuthStore);
    expect(store.isLoggedIn()).toBe(false);
    expect(store.token()).toBeNull();
    expect(store.producer()).toBeNull();
  });

  it('save guarda token, expiresAt y producer en localStorage (cotizador.session)', () => {
    const store = TestBed.inject(AuthStore);
    store.save(LOGIN_RESPONSE);

    expect(store.isLoggedIn()).toBe(true);
    expect(store.token()).toBe(LOGIN_RESPONSE.token);
    expect(store.expiresAt()).toBe('2026-11-20T18:00:00-03:00');
    expect(store.producer()?.fullName).toBe('Ana Torres');
    expect(JSON.parse(localStorage.getItem(SESSION_STORAGE_KEY)!)).toEqual({
      token: LOGIN_RESPONSE.token,
      expiresAt: LOGIN_RESPONSE.expiresAt,
      producer: LOGIN_RESPONSE.producer,
    });
  });

  it('recupera la sesión guardada al iniciar', () => {
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(LOGIN_RESPONSE));
    const store = TestBed.inject(AuthStore);
    expect(store.isLoggedIn()).toBe(true);
    expect(store.producer()?.id).toBe(1);
  });

  it('una sesión vencida no cuenta como logueado (P13)', () => {
    vi.setSystemTime(new Date('2026-11-20T18:00:01-03:00'));
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(LOGIN_RESPONSE));
    expect(TestBed.inject(AuthStore).isLoggedIn()).toBe(false);
  });

  it('isLoggedIn usa la hora actual en cada consulta: después de las 18:00 deja de estar logueado', () => {
    const store = TestBed.inject(AuthStore);
    store.save(LOGIN_RESPONSE);
    expect(store.isLoggedIn()).toBe(true);

    vi.setSystemTime(new Date('2026-11-20T18:00:01-03:00'));
    expect(store.isLoggedIn()).toBe(false);
  });

  it('clear borra la sesión', () => {
    const store = TestBed.inject(AuthStore);
    store.save(LOGIN_RESPONSE);
    store.clear();
    expect(store.isLoggedIn()).toBe(false);
    expect(store.token()).toBeNull();
    expect(localStorage.getItem(SESSION_STORAGE_KEY)).toBeNull();
  });

  it('ignora un valor guardado que no es una sesión', () => {
    localStorage.setItem(SESSION_STORAGE_KEY, '{no es json');
    expect(TestBed.inject(AuthStore).isLoggedIn()).toBe(false);
  });
});
