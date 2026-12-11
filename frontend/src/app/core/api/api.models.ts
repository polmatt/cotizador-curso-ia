/**
 * Interfaces del contrato de la API (02-api). Copian exactamente sus nombres y tipos;
 * si falta un campo, primero se cambia 02-api. Los importes, tasas y factores son `number`.
 */

// ---- Códigos de dominio (README §4) ----

export type DocumentType = 'DNI' | 'CUIT';
export type CustomerType = 'PERSON' | 'COMPANY';
export type VehicleTypeCode = 'AUTO' | 'MOTO' | 'CAMIONETA' | 'CAMION';
export type QuoteStatus = 'CALCULATED' | 'EMITTED' | 'EXPIRED';
export type PolicyStatus = 'ACTIVE' | 'EXPIRED';
export type BreakdownStepCode = 'PLAN_BASE' | 'ZONE' | 'USAGE' | 'VEHICLE_AGE' | 'DRIVER_AGE';

// ---- Errores (02-api §2) ----

export interface ApiFieldError {
  field: string;
  code: string;
  message: string;
}

export interface ApiError {
  code: string;
  message: string;
  fields: ApiFieldError[];
}

// ---- Autenticación (02-api §3) ----

export interface LoginRequest {
  email: string;
  password: string;
}

export interface Producer {
  id: number;
  fullName: string;
  email: string;
  licenseNumber: string;
}

export interface LoginResponse {
  token: string;
  /** Fecha y hora con offset: `2026-11-20T18:00:00-03:00`. */
  expiresAt: string;
  producer: Producer;
}

// ---- Clientes (02-api §4) ----

export interface CustomerLocation {
  id: number;
  name: string;
  province: string;
  zoneCode: string;
}

export interface CustomerResponse {
  id: number;
  documentType: DocumentType;
  documentNumber: string;
  customerType: CustomerType;
  firstName: string | null;
  lastName: string | null;
  businessName: string | null;
  /** Fecha `2004-03-15`. */
  birthDate: string | null;
  age: number | null;
  email: string;
  phone: string;
  address: string;
  postalCode: string;
  location: CustomerLocation;
}

// ---- Catálogos (02-api §5) ----

export interface VehicleTypeOption {
  code: VehicleTypeCode;
  name: string;
}

/** Elemento de marcas, modelos y versiones: `{ "id": 2, "name": "Volkswagen" }`. */
export interface CatalogItem {
  id: number;
  name: string;
}

export interface UsageTypeOption {
  code: string;
  name: string;
}

export interface Plan {
  code: string;
  name: string;
  description: string;
  monthlyRate: number;
}

export interface Valuation {
  versionId: number;
  year: number;
  vehicleAge: number;
  value0km: number;
  suggestedAmount: number;
  minAmount: number;
  maxAmount: number;
}

// ---- Cotizaciones (02-api §6) ----

export interface QuoteInput {
  documentType: DocumentType;
  documentNumber: string;
  vehicleType: VehicleTypeCode;
  year: number;
  versionId: number;
  usageType: string;
  plate: string;
  planCode: string;
  insuredAmount: number;
}

export interface QuoteVehicle {
  vehicleType: VehicleTypeCode;
  year: number;
  vehicleAge: number;
  brand: CatalogItem;
  model: CatalogItem;
  version: CatalogItem;
  usageType: UsageTypeOption;
  plate: string;
}

export interface QuotePlan {
  code: string;
  name: string;
  description: string;
}

export interface QuoteValuation {
  value0km: number;
  suggestedAmount: number;
  minAmount: number;
  maxAmount: number;
}

export interface QuoteFactors {
  planRate: number;
  zoneCode: string;
  zoneFactor: number;
  usageFactor: number;
  vehicleAgeFactor: number;
  driverAge: number | null;
  driverAgeFactor: number;
}

export interface BreakdownStep {
  step: BreakdownStepCode;
  operand: number;
  amount: number;
}

export interface QuoteCalculation {
  customer: CustomerResponse;
  vehicle: QuoteVehicle;
  plan: QuotePlan;
  valuation: QuoteValuation;
  insuredAmount: number;
  factors: QuoteFactors;
  breakdown: BreakdownStep[];
  monthlyPremium: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
}

export interface QuoteDetail extends QuoteCalculation {
  number: string;
  status: QuoteStatus;
  /** Fecha y hora con offset: `2026-11-20T10:00:00-03:00`. */
  createdAt: string;
  /** Fecha `2026-11-20`. */
  quoteDate: string;
  /** Fecha `2026-12-05`. */
  expiresAt: string;
  policyNumber: string | null;
}

export interface QuoteListItem {
  number: string;
  createdAt: string;
  status: QuoteStatus;
  customerName: string;
  vehicleType: VehicleTypeCode;
  brandName: string;
  modelName: string;
  planName: string;
  totalAmount: number;
}

// ---- Pólizas (02-api §7) ----

export interface EmitPolicyRequest {
  /** Fecha `2026-11-20`. */
  startDate: string;
}

export interface PolicyDetail {
  number: string;
  status: PolicyStatus;
  startDate: string;
  endDate: string;
  issuedAt: string;
  quoteNumber: string;
  customer: CustomerResponse;
  vehicle: QuoteVehicle;
  plan: QuotePlan;
  insuredAmount: number;
  monthlyPremium: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
}
