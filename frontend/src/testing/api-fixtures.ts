/**
 * Respuestas simuladas para los tests, copiadas de los JSON de 02-api y de los datos de
 * 05-datos-iniciales (Ejemplo 1 del manual: Lucía Fernández, VW Gol Base 2018, Terceros completo).
 */
import {
  CustomerResponse,
  LoginResponse,
  Plan,
  PolicyDetail,
  QuoteCalculation,
  QuoteDetail,
  QuoteListItem,
  Valuation,
} from '../app/core/api/api.models';

/** 02-api §3. */
export const LOGIN_RESPONSE: LoginResponse = {
  token: 'eyJhbGciOiJIUzI1NiJ9.test',
  expiresAt: '2026-11-20T18:00:00-03:00',
  producer: {
    id: 1,
    fullName: 'Ana Torres',
    email: 'ana.torres@aseguradora.test',
    licenseNumber: '12345',
  },
};

/** 02-api §4 y CA-CLI-01. */
export const LUCIA: CustomerResponse = {
  id: 1,
  documentType: 'DNI',
  documentNumber: '30123456',
  customerType: 'PERSON',
  firstName: 'Lucía',
  lastName: 'Fernández',
  businessName: null,
  birthDate: '2004-03-15',
  age: 22,
  email: 'lucia.fernandez@correo.test',
  phone: '11 4555-0101',
  address: 'Av. Corrientes 1234, piso 3 A',
  postalCode: 'C1043',
  location: { id: 1, name: 'CABA', province: 'CABA', zoneCode: 'ZONA_1' },
};

/** 05-datos-iniciales §9.1 (dato de test): Tomás Medina, 17 años. */
export const TOMAS: CustomerResponse = {
  id: 902,
  documentType: 'DNI',
  documentNumber: '45123456',
  customerType: 'PERSON',
  firstName: 'Tomás',
  lastName: 'Medina',
  businessName: null,
  birthDate: '2008-11-21',
  age: 17,
  email: 'tomas.medina@correo.test',
  phone: '11 4555-0902',
  address: 'Calle Falsa 102',
  postalCode: 'B1754',
  location: { id: 3, name: 'La Matanza', province: 'Buenos Aires', zoneCode: 'ZONA_2' },
};

/** 02-api §5 (CA-VEH-01). */
export const VEHICLE_TYPES = [
  { code: 'AUTO', name: 'Auto' },
  { code: 'MOTO', name: 'Moto' },
  { code: 'CAMIONETA', name: 'Camioneta' },
  { code: 'CAMION', name: 'Camión' },
];

/** 02-api §5 (CA-VEH-02 a): 2026 … 2010. */
export const YEARS = Array.from({ length: 17 }, (_, i) => 2026 - i);

/** 05-datos-iniciales §5 (CA-PLAN-01). */
export const PLANS: Plan[] = [
  {
    code: 'RC',
    name: 'RC — Responsabilidad civil',
    description: 'Daños a terceros',
    monthlyRate: 0.001,
  },
  {
    code: 'THIRD_PARTY_FULL',
    name: 'Terceros completo',
    description:
      'RC + robo e incendio totales y parciales + destrucción total + granizo + cristales',
    monthlyRate: 0.0025,
  },
  {
    code: 'ALL_RISK',
    name: 'Todo riesgo',
    description: 'Terceros completo + daños parciales al propio vehículo',
    monthlyRate: 0.0045,
  },
];

/** CA-VEH-04: AUTO 2017 y AUTO 2018 (Fiat, Toyota, Volkswagen). */
export const AUTO_BRANDS = [
  { id: 3, name: 'Fiat' },
  { id: 1, name: 'Toyota' },
  { id: 2, name: 'Volkswagen' },
];

/** CA-VEH-05 b: AUTO 2018 Volkswagen. */
export const VW_MODELS_2018 = [
  { id: 3, name: 'Gol' },
  { id: 4, name: 'Polo' },
];

/** CA-VEH-07: versiones del Gol. */
export const GOL_VERSIONS = [
  { id: 5, name: 'Base' },
  { id: 6, name: 'Full' },
];

/** 05-datos-iniciales §8.2: versiones del Polo. */
export const POLO_VERSIONS = [
  { id: 7, name: 'Base' },
  { id: 8, name: 'Full' },
];

/** CA-VEH-10. */
export const AUTO_USAGE_TYPES = [
  { code: 'PRIVATE', name: 'Particular' },
  { code: 'COMMERCIAL', name: 'Comercial' },
  { code: 'TAXI', name: 'Taxi / remís' },
  { code: 'DELIVERY', name: 'Delivery' },
];

export const MOTO_USAGE_TYPES = [
  { code: 'PRIVATE', name: 'Particular' },
  { code: 'COMMERCIAL', name: 'Comercial' },
  { code: 'DELIVERY', name: 'Delivery' },
];

/** 02-api §5 y CA-SUM-01: Gol Base 2018. */
export const GOL_BASE_2018_VALUATION: Valuation = {
  versionId: 5,
  year: 2018,
  vehicleAge: 8,
  value0km: 18000000.0,
  suggestedAmount: 10800000.0,
  minAmount: 8640000.0,
  maxAmount: 12960000.0,
};

/** Polo Base (0 km 28.000.000, 05-datos-iniciales §8.2) en 2018: 8 años → 60 % (S2). Para CA-UI-05. */
export const POLO_BASE_2018_VALUATION: Valuation = {
  versionId: 7,
  year: 2018,
  vehicleAge: 8,
  value0km: 28000000.0,
  suggestedAmount: 16800000.0,
  minAmount: 13440000.0,
  maxAmount: 20160000.0,
};

/** 02-api §6.2 y CA-CALC-01. */
export const IN1_CALCULATION: QuoteCalculation = {
  customer: LUCIA,
  vehicle: {
    vehicleType: 'AUTO',
    year: 2018,
    vehicleAge: 8,
    brand: { id: 2, name: 'Volkswagen' },
    model: { id: 3, name: 'Gol' },
    version: { id: 5, name: 'Base' },
    usageType: { code: 'PRIVATE', name: 'Particular' },
    plate: 'ABC123',
  },
  plan: {
    code: 'THIRD_PARTY_FULL',
    name: 'Terceros completo',
    description:
      'RC + robo e incendio totales y parciales + destrucción total + granizo + cristales',
  },
  valuation: {
    value0km: 18000000.0,
    suggestedAmount: 10800000.0,
    minAmount: 8640000.0,
    maxAmount: 12960000.0,
  },
  insuredAmount: 10800000.0,
  factors: {
    planRate: 0.0025,
    zoneCode: 'ZONA_1',
    zoneFactor: 1.2,
    usageFactor: 1.0,
    vehicleAgeFactor: 1.1,
    driverAge: 22,
    driverAgeFactor: 1.3,
  },
  breakdown: [
    { step: 'PLAN_BASE', operand: 0.0025, amount: 27000.0 },
    { step: 'ZONE', operand: 1.2, amount: 32400.0 },
    { step: 'USAGE', operand: 1.0, amount: 32400.0 },
    { step: 'VEHICLE_AGE', operand: 1.1, amount: 35640.0 },
    { step: 'DRIVER_AGE', operand: 1.3, amount: 46332.0 },
  ],
  monthlyPremium: 46332.0,
  taxRate: 0.21,
  taxAmount: 9729.72,
  totalAmount: 56061.72,
};

/** 02-api §6.5 y CA-COT-01. */
export const IN1_QUOTE_DETAIL: QuoteDetail = {
  number: 'COT-2026-000001',
  status: 'CALCULATED',
  createdAt: '2026-11-20T10:00:00-03:00',
  quoteDate: '2026-11-20',
  expiresAt: '2026-12-05',
  policyNumber: null,
  ...IN1_CALCULATION,
};

/** 02-api §6.6. */
export const QUOTE_LIST: QuoteListItem[] = [
  {
    number: 'COT-2026-000001',
    createdAt: '2026-11-20T10:00:00-03:00',
    status: 'CALCULATED',
    customerName: 'Lucía Fernández',
    vehicleType: 'AUTO',
    brandName: 'Volkswagen',
    modelName: 'Gol',
    planName: 'Terceros completo',
    totalAmount: 56061.72,
  },
];

/** 02-api §7.2 y CA-EMI-01/02. */
export const IN1_POLICY: PolicyDetail = {
  number: 'POL-2026-000001',
  status: 'ACTIVE',
  startDate: '2026-11-20',
  endDate: '2027-11-20',
  issuedAt: '2026-11-20T11:00:00-03:00',
  quoteNumber: 'COT-2026-000001',
  customer: LUCIA,
  vehicle: IN1_CALCULATION.vehicle,
  plan: IN1_CALCULATION.plan,
  insuredAmount: 10800000.0,
  monthlyPremium: 46332.0,
  taxRate: 0.21,
  taxAmount: 9729.72,
  totalAmount: 56061.72,
};

/** Cuerpo de error de la API (02-api §2.1). */
export function apiError(code: string, message: string, fields: unknown[] = []) {
  return { code, message, fields };
}

/** Texto del `<dd>` que sigue al `<dt>` con esa etiqueta (bloques de solo lectura). */
export function dataValue(root: HTMLElement, label: string): string | undefined {
  const dt = Array.from(root.querySelectorAll('dt')).find((d) => d.textContent?.trim() === label);
  return dt?.nextElementSibling?.textContent?.replace(/\s+/g, ' ').trim();
}
