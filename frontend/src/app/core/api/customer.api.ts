import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { CustomerResponse, DocumentType } from './api.models';

/** Búsqueda de clientes (02-api §4). Sin estado. */
@Injectable({ providedIn: 'root' })
export class CustomerApi {
  private readonly http = inject(HttpClient);

  find(documentType: DocumentType, documentNumber: string): Observable<CustomerResponse> {
    const params = new HttpParams()
      .set('documentType', documentType)
      .set('documentNumber', documentNumber);
    return this.http.get<CustomerResponse>('/api/customers', { params });
  }
}
