---
paths:
  - "backend/**"
---

# Backend: decisiones

Resumen de lo decidido. El detalle está en `docs/spec/03-backend.md`, `02-api.md` y `01-modelo-de-datos.md`.

## Estructura

- Paquete raíz `ar.com.aseguradora.cotizador`, organizado **por funcionalidad** (03 §1). No se usa Lombok: los DTOs son `record`.
- Controllers finos (sin lógica). Services `@Transactional`; las lecturas que pueden pasar algo a vencido **no** son `readOnly` (D12).
- Las entidades JPA nunca salen de la persistencia: siempre se mapean a un DTO. El JSON es **exactamente** el de 02-api (nombres, `null` explícitos, decimales).
- Los DTOs de entrada usan `String` para los códigos (`vehicleType`, `usageType`, `planCode`): un valor desconocido es `INVALID_VALUE`, no un error de deserialización.
- No hay `PUT`, `PATCH` ni `DELETE` (Q4).

## Reglas de negocio

- Constantes de negocio solo en `BusinessRules` (03 §2). Las tarifas (tasas, factores, impuesto) están en la base, nunca en el código.
- "Hoy" y "ahora" salen **siempre** del `Clock` inyectado: `LocalDate.now(clock)`. Llamar a `now()` sin argumento está prohibido (lo controla un hook).
- Importes: `BigDecimal`, nunca `double`. Sin redondeos intermedios; `HALF_UP` a 2 decimales solo al final (03 §5.2, P2, P3).
- `PremiumCalculator` y `ValuationCalculator` son Java puro, sin Spring ni base de datos.
- Visibilidad: toda consulta de cotizaciones o pólizas filtra por `producer_id` **en la query** (03 §6.2). "No existe" y "es de otro" dan el mismo 404.
- Numeración con `number_sequences` y `SELECT … FOR UPDATE`, dentro de la transacción que inserta (03 §7.2).
- El paso a vencida se hace y se guarda al consultar; no hay procesos programados (03 §7.3).

## Errores

- La única excepción de negocio es `BusinessException(ErrorCode, args)`. Su única subclase es `QuoteExpiredException`, solo para el `noRollbackFor` de la emisión (03 §7.4, §8). `GlobalExceptionHandler` arma `{ code, message, fields }` (03 §8).
- Códigos y mensajes: **exactamente** los de 02-api §2.2 y §2.3. No inventes códigos ni textos.

## Seguridad

- JWT HS256 sin estado; el secreto viene de `APP_JWT_SECRET` (variable de entorno). Nunca se loguean contraseñas ni tokens.
