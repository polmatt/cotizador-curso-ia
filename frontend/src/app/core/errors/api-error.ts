import { HttpErrorResponse } from '@angular/common/http';

import { UNEXPECTED_ERROR_MESSAGE } from '../../shared/labels';
import { ApiError } from '../api/api.models';

export type { ApiError, ApiFieldError } from '../api/api.models';

/** Código de un error inesperado (500 o error de red): lo resuelve el `errorInterceptor` con un aviso. */
export const UNEXPECTED_ERROR_CODE = 'INTERNAL_ERROR';
/** Sesión inválida o vencida: el `errorInterceptor` limpia la sesión y va a `/login`. */
export const UNAUTHENTICATED_CODE = 'UNAUTHENTICATED';

export function isApiError(value: unknown): value is ApiError {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Partial<ApiError>;
  return typeof candidate.code === 'string' && typeof candidate.message === 'string';
}

/** Error que ya se resolvió de forma global (aviso o vuelta al login): la pantalla no lo muestra. */
export function isHandledGlobally(error: ApiError): boolean {
  return error.code === UNEXPECTED_ERROR_CODE || error.code === UNAUTHENTICATED_CODE;
}

/** `true` si la respuesta es un error de red, un 5xx o no tiene el formato de error de la API. */
export function isUnexpected(response: HttpErrorResponse): boolean {
  return response.status === 0 || response.status >= 500 || !isApiError(response.error);
}

/** Convierte la respuesta de error en `ApiError` (02-api §2.1). */
export function toApiError(response: HttpErrorResponse): ApiError {
  if (isUnexpected(response)) {
    return { code: UNEXPECTED_ERROR_CODE, message: UNEXPECTED_ERROR_MESSAGE, fields: [] };
  }
  const body = response.error as ApiError;
  return {
    code: body.code,
    message: body.message,
    fields: Array.isArray(body.fields) ? body.fields : [],
  };
}
