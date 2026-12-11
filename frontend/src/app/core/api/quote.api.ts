import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { QuoteCalculation, QuoteDetail, QuoteInput, QuoteListItem } from './api.models';

/** Cotizaciones (02-api §6). Sin estado. */
@Injectable({ providedIn: 'root' })
export class QuoteApi {
  private readonly http = inject(HttpClient);

  calculate(input: QuoteInput): Observable<QuoteCalculation> {
    return this.http.post<QuoteCalculation>('/api/quotes/calculate', input);
  }

  save(input: QuoteInput): Observable<QuoteDetail> {
    return this.http.post<QuoteDetail>('/api/quotes', input);
  }

  list(): Observable<QuoteListItem[]> {
    return this.http.get<QuoteListItem[]>('/api/quotes');
  }

  get(number: string): Observable<QuoteDetail> {
    return this.http.get<QuoteDetail>(`/api/quotes/${encodeURIComponent(number)}`);
  }
}
