import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { LOGIN_RESPONSE } from '../../../testing/api-fixtures';
import { authInterceptor } from './auth.interceptor';
import { AuthStore } from './auth.store';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 10, 20, 10, 0));
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    TestBed.inject(AuthStore).save(LOGIN_RESPONSE);
  });

  afterEach(() => {
    httpMock.verify();
    vi.useRealTimers();
    localStorage.clear();
  });

  it('agrega Authorization: Bearer a las peticiones a /api', () => {
    http.get('/api/quotes').subscribe();
    const req = httpMock.expectOne('/api/quotes');
    expect(req.request.headers.get('Authorization')).toBe(`Bearer ${LOGIN_RESPONSE.token}`);
    req.flush([]);
  });

  it('no lo agrega al login', () => {
    http.post('/api/auth/login', {}).subscribe();
    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush(LOGIN_RESPONSE);
  });

  it('no lo agrega fuera de /api', () => {
    http.get('/assets/x.json').subscribe();
    const req = httpMock.expectOne('/assets/x.json');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('sin sesión no agrega el encabezado', () => {
    TestBed.inject(AuthStore).clear();
    http.get('/api/quotes').subscribe();
    const req = httpMock.expectOne('/api/quotes');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });
});
