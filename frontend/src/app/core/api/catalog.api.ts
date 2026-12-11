import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CatalogItem,
  Plan,
  UsageTypeOption,
  Valuation,
  VehicleTypeCode,
  VehicleTypeOption,
} from './api.models';

/** Catálogos y valuación (02-api §5). Sin estado. */
@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);

  vehicleTypes(): Observable<VehicleTypeOption[]> {
    return this.http.get<VehicleTypeOption[]>('/api/catalog/vehicle-types');
  }

  years(): Observable<number[]> {
    return this.http.get<number[]>('/api/catalog/years');
  }

  brands(vehicleType: VehicleTypeCode, year: number): Observable<CatalogItem[]> {
    const params = new HttpParams().set('vehicleType', vehicleType).set('year', year);
    return this.http.get<CatalogItem[]>('/api/catalog/brands', { params });
  }

  models(vehicleType: VehicleTypeCode, year: number, brandId: number): Observable<CatalogItem[]> {
    const params = new HttpParams()
      .set('vehicleType', vehicleType)
      .set('year', year)
      .set('brandId', brandId);
    return this.http.get<CatalogItem[]>('/api/catalog/models', { params });
  }

  versions(modelId: number): Observable<CatalogItem[]> {
    const params = new HttpParams().set('modelId', modelId);
    return this.http.get<CatalogItem[]>('/api/catalog/versions', { params });
  }

  usageTypes(vehicleType: VehicleTypeCode): Observable<UsageTypeOption[]> {
    const params = new HttpParams().set('vehicleType', vehicleType);
    return this.http.get<UsageTypeOption[]>('/api/catalog/usage-types', { params });
  }

  plans(): Observable<Plan[]> {
    return this.http.get<Plan[]>('/api/catalog/plans');
  }

  valuation(versionId: number, year: number): Observable<Valuation> {
    const params = new HttpParams().set('versionId', versionId).set('year', year);
    return this.http.get<Valuation>('/api/valuations', { params });
  }
}
