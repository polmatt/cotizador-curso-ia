import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EmitPolicyRequest, PolicyDetail } from './api.models';

/** Pólizas (02-api §7). Sin estado. */
@Injectable({ providedIn: 'root' })
export class PolicyApi {
  private readonly http = inject(HttpClient);

  emit(quoteNumber: string, request: EmitPolicyRequest): Observable<PolicyDetail> {
    return this.http.post<PolicyDetail>(
      `/api/quotes/${encodeURIComponent(quoteNumber)}/policy`,
      request,
    );
  }

  get(number: string): Observable<PolicyDetail> {
    return this.http.get<PolicyDetail>(`/api/policies/${encodeURIComponent(number)}`);
  }
}
