# 03 — Backend

> Java 21 · Spring Boot 3.5 · Maven · PostgreSQL 16 · Flyway. Implementa el contrato de [02-api.md](02-api.md) sobre el modelo de [01-modelo-de-datos.md](01-modelo-de-datos.md).

---

## 1. Estructura

Paquete raíz: `ar.com.aseguradora.cotizador`. Organización **por funcionalidad**: cada paquete tiene su controller, service, repository, entidades y DTOs.

```
backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/ar/com/aseguradora/cotizador/
    │   │   ├── CotizadorApplication.java
    │   │   ├── common/      ClockConfig, BusinessRules, ErrorCode, BusinessException,
    │   │   │                ApiError, GlobalExceptionHandler, MoneyFormatter
    │   │   ├── security/    SecurityConfig, JwtService, CurrentProducer
    │   │   ├── auth/        AuthController, AuthService, Producer, ProducerRepository
    │   │   ├── customer/    CustomerController, CustomerService, DocumentValidator,
    │   │   │                Customer, Location, repositorios
    │   │   ├── catalog/     CatalogController, CatalogService, Brand, VehicleModel,
    │   │   │                VehicleVersion, VehicleValuation, UsageType, Plan, repositorios
    │   │   ├── tariff/      TariffService (zonas, factores, parámetros), entidades
    │   │   ├── pricing/     ValuationCalculator, PremiumCalculator (Java puro, sin Spring),
    │   │   │                QuoteCalculationService (orquesta validaciones y cálculo)
    │   │   ├── quote/       QuoteController, QuoteService, Quote, QuoteRepository
    │   │   ├── policy/      PolicyController, PolicyService, Policy, PolicyRepository
    │   │   └── numbering/   NumberSequenceService
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/   V1…V4 (ver 01-modelo §4)
    └── test/
        ├── java/…           tests por funcionalidad (ver §9)
        └── resources/
            ├── application-test.yml
            └── db/testdata/V1000__test_data.sql
```

Dependencias: `spring-boot-starter-web`, `-data-jpa`, `-validation`, `-security`, `-oauth2-resource-server`, `flyway-core`, `flyway-database-postgresql`, `postgresql`. Para tests: `spring-boot-starter-test`, `spring-security-test`, `testcontainers` (`postgresql`, `junit-jupiter`). No se usa Lombok: los DTOs son `record`.

---

## 2. Convenciones de código

- **Controllers** finos: reciben el DTO, obtienen el productor actual y delegan en el service. No tienen lógica.
- **Services** transaccionales (`@Transactional`). Las lecturas que pueden pasar algo a vencido **no** son `readOnly` (D12).
- **Entidades JPA** solo en la capa de persistencia. Nunca se serializan directamente: siempre se mapean a un DTO.
- **`PremiumCalculator` y `ValuationCalculator`** son clases puras (sin Spring ni base de datos). Reciben valores y devuelven valores, para poder probar las reglas 7.x y S1–S4 con tests unitarios.
- Los DTOs de entrada usan `String` para los códigos (`vehicleType`, `usageType`, `planCode`). Así, un valor desconocido produce un error de campo `INVALID_VALUE` en vez de un error de deserialización.
- Las constantes de negocio están en un solo lugar:

```java
public final class BusinessRules {
    public static final int MIN_VEHICLE_YEAR = 2010;                          // V3
    public static final int MIN_CUSTOMER_AGE = 18;                            // C5
    public static final BigDecimal DEPRECIATION_PER_YEAR = new BigDecimal("0.05"); // S2
    public static final BigDecimal MIN_RESIDUAL_PCT = new BigDecimal("0.30");      // S2
    public static final BigDecimal MIN_RANGE_PCT = new BigDecimal("0.80");         // S3
    public static final BigDecimal MAX_RANGE_PCT = new BigDecimal("1.20");         // S3
    public static final int QUOTE_VALIDITY_DAYS = 15;                         // Q3
    public static final int MAX_START_DATE_DAYS = 30;                         // E4
    public static final int POLICY_TERM_YEARS = 1;                            // E5
}
```

Las **tarifas** (tasas, factores, impuesto) no van acá: están en la base (01-modelo §3.2–3.8).

---

## 3. Configuración

### 3.1. Reloj y zona horaria

```java
@Configuration
public class ClockConfig {
    public static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    @Bean Clock clock() { return Clock.system(ZONE); }
}
```

- Todo "hoy" se obtiene con `LocalDate.now(clock)` y todo instante con `OffsetDateTime.now(clock)`.
- Está **prohibido** llamar a `now()` sin `clock`. Así los criterios pueden usar fechas fijas.
- En los tests se reemplaza por un `MutableClock` (`@Primary`), que arranca en `2026-11-20T10:00:00-03:00` y se puede mover con `setInstant(…)`.
- La JVM y la conexión JDBC usan `America/Argentina/Buenos_Aires` (`spring.jpa.properties.hibernate.jdbc.time_zone`).

### 3.2. `application.yml`

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/cotizador}
    username: ${DB_USER:cotizador}
    password: ${DB_PASSWORD:cotizador}
  jpa:
    hibernate.ddl-auto: validate
    open-in-view: false
    properties.hibernate.jdbc.time_zone: America/Argentina/Buenos_Aires
  flyway:
    locations: classpath:db/migration
  jackson:
    serialization.write-dates-as-timestamps: false
    time-zone: America/Argentina/Buenos_Aires
app:
  jwt:
    secret: ${APP_JWT_SECRET}      # mínimo 32 bytes; obligatorio
    expiration: PT8H                # decisión P13
```

`application-test.yml` agrega `classpath:db/testdata` a `spring.flyway.locations` y define un `APP_JWT_SECRET` fijo de prueba.

---

## 4. Validaciones

### 4.1. Formatos (`DocumentValidator` y validación del DTO)

| Dato | Regla | Implementación |
| --- | --- | --- |
| DNI (C3) | `^[0-9]{7,8}$`. No se aceptan puntos ni espacios (P5). | Regex |
| CUIT (C4) | `^[0-9]{2}-?[0-9]{8}-?[0-9]$`. Se normaliza sacando los guiones. Después se valida el dígito verificador. | Ver algoritmo |
| Patente (V6) | `^[A-Za-z]{3}[0-9]{3}$`. Se guarda con `toUpperCase(Locale.ROOT)` (P6). | Regex + normalización |

**Dígito verificador del CUIT** (decisión P7):

```
pesos = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2]
suma  = Σ dígito[i] × pesos[i]   para i = 0..9
r     = 11 − (suma mod 11)
si r = 11 → dv = 0
si r = 10 → CUIT inválido
si no     → dv = r
válido si dv == dígito[10]
```

Ejemplo: `30-71234567-1` → suma 142 → 142 mod 11 = 10 → r = 1 → válido.

### 4.2. Edad del cliente (C5, 7.6)

- `edad = Period.between(birthDate, hoy).getYears()` (años cumplidos a la fecha de cálculo, decisión 31 del relevamiento).
- Quien cumple 18 hoy **puede** cotizar (tiene 18).
- Empresas: sin edad; factor `COMPANY_DRIVER_FACTOR`.
- Al **guardar**, "hoy" es la fecha en que se guarda (el backend recalcula, D9).

### 4.3. Año del vehículo (V3)

`2010 <= year <= hoy.getYear()`. La antigüedad es `hoy.getYear() − year` (manual 7.5).

---

## 5. Cálculos

### 5.1. Valuación — `ValuationCalculator` (S1–S6)

Entrada: `value0km`, `vehicleYear`, `today`. Salida: `vehicleAge`, `suggested`, `min`, `max`.

```
antigüedad = today.year − vehicleYear
porcentaje = max(1 − 0,05 × antigüedad, 0,30)
sugerido   = redondearAMiles(value0km × porcentaje)
mínimo     = redondearAMiles(sugerido × 0,80)      // sobre el sugerido YA redondeado (P1)
máximo     = redondearAMiles(sugerido × 1,20)

redondearAMiles(x) = x.divide(1000).setScale(0, HALF_UP).multiply(1000).setScale(2)
```

- Si la versión no tiene fila en `vehicle_valuations` → `NO_VALUATION` (S6).
- La suma asegurada es válida si `mínimo <= insuredAmount <= máximo` (extremos incluidos, S5).

### 5.2. Prima — `PremiumCalculator` (manual 7)

Entrada: `insuredAmount`, `planRate`, `zoneFactor`, `usageFactor`, `vehicleAgeFactor`, `driverAgeFactor`, `taxRate`.

```java
BigDecimal raw = insuredAmount
        .multiply(planRate)
        .multiply(zoneFactor)
        .multiply(usageFactor)
        .multiply(vehicleAgeFactor)
        .multiply(driverAgeFactor);              // exacto: sin MathContext, sin redondeos intermedios
BigDecimal monthlyPremium = raw.setScale(2, RoundingMode.HALF_UP);
BigDecimal taxAmount = monthlyPremium.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);   // P2
BigDecimal totalAmount = monthlyPremium.add(taxAmount);
```

**Desglose** (`breakdown`): se arma multiplicando en el mismo orden (`PLAN_BASE`, `ZONE`, `USAGE`, `VEHICLE_AGE`, `DRIVER_AGE`). Cada `amount` es el acumulado **sin redondear** hasta ese paso, redondeado a 2 decimales solo para la respuesta (P3). Cuando se lee una cotización guardada, el desglose se reconstruye con los factores del snapshot.

**Búsqueda de factores** (`TariffService`):

| Factor | Origen |
| --- | --- |
| `planRate` | `plans.monthly_rate` |
| `zoneFactor` | `zones.factor` de la zona de la localidad del cliente (C7) |
| `usageFactor` | `usage_types.factor` |
| `vehicleAgeFactor` | Fila de `vehicle_age_factors` que contiene la antigüedad |
| `driverAgeFactor` | Persona: fila de `driver_age_factors` que contiene la edad. Empresa: `tariff_parameters.COMPANY_DRIVER_FACTOR` |
| `taxRate` | `tariff_parameters.TAX_RATE` |

Si no se encuentra un factor (error de datos) → `INTERNAL_ERROR` y log con el detalle. No es un error de usuario.

### 5.3. `QuoteCalculationService`

Lo usan tanto `POST /quotes/calculate` como `POST /quotes`. Ejecuta las reglas de 02-api §6.1 en el orden indicado y devuelve un objeto `QuoteCalculationResult` (valores de entrada normalizados, valuación, factores e importes). Ese objeto se mapea a `QuoteCalculation` o se persiste como `Quote`.

---

## 6. Seguridad

### 6.1. Autenticación (manual 5.1, D2)

- `SecurityFilterChain`: sin estado (`SessionCreationPolicy.STATELESS`), CSRF deshabilitado, `/api/auth/login` público y el resto `authenticated()`.
- Resource server JWT con `NimbusJwtDecoder.withSecretKey(…)` (HS256). El `JwtTimestampValidator` usa el `Clock` del sistema (`setClock`) con tolerancia `Duration.ZERO`, para que el vencimiento sea testeable.
- `JwtService` emite el token con `NimbusJwtEncoder`. Claims: `sub` = id del productor, `email`, `name`, `iat` y `exp` = `iat + app.jwt.expiration`.
- Contraseñas con `BCryptPasswordEncoder` (costo 10). Si el email no existe, igual se ejecuta una comparación BCrypt de relleno (evita distinguir casos por tiempo) y se responde `INVALID_CREDENTIALS`.
- `AuthenticationEntryPoint` propio: responde `401 UNAUTHENTICATED` con el formato de error de la API.
- Nunca se loguean contraseñas ni tokens.

### 6.2. Visibilidad (Q5, E10)

- `CurrentProducer.id()` obtiene el id desde `sub` del JWT.
- **Todas** las consultas de cotizaciones filtran por `producer_id` en la query (`findByNumberAndProducerId`). No se busca primero y se compara después.
- Las pólizas se buscan con un join a su cotización: `WHERE p.number = :number AND q.producer_id = :producerId`.
- Si no hay resultado → `QUOTE_NOT_FOUND` / `POLICY_NOT_FOUND` (mismo resultado para "no existe" y "es de otro").

---

## 7. Casos de uso

### 7.1. Guardar cotización (Q1–Q7)

`QuoteService.create(input, producerId)` — `@Transactional`:

1. `QuoteCalculationService.calculate(input, hoy)`. Si falla, nada se guarda.
2. `number = NumberSequenceService.next(COT, hoy.getYear())`.
3. Inserta `Quote` con `status = CALCULATED`, `created_at = now(clock)`, `quote_date = hoy`, `expires_at = hoy + 15 días` y todos los valores del snapshot.
4. Devuelve `QuoteDetail` (201).

### 7.2. Numeración (Q7, E9, D7)

`NumberSequenceService.next(type, year)` — se ejecuta **dentro** de la transacción que inserta la cotización o la póliza:

```sql
INSERT INTO number_sequences (sequence_type, year, last_value)
VALUES (:type, :year, 0)
ON CONFLICT (sequence_type, year) DO NOTHING;

SELECT last_value FROM number_sequences
WHERE sequence_type = :type AND year = :year
FOR UPDATE;

UPDATE number_sequences SET last_value = last_value + 1
WHERE sequence_type = :type AND year = :year;
```

- Número = `type + "-" + year + "-" + String.format("%06d", last_value + 1)`.
- `year` = año (hora argentina) de la fecha de creación de la cotización o de **emisión** de la póliza. Una póliza emitida el 01/01/2027 a partir de una cotización de 2026 es `POL-2027-…`.
- El bloqueo de fila hace que dos guardados simultáneos reciban números distintos y consecutivos. Si la transacción se revierte, el número no se consume.

### 7.3. Paso a vencida (8.1, 8.2, D10, D12)

No hay procesos programados. El cambio se hace y se guarda al consultar:

| Momento | Sentencia |
| --- | --- |
| `GET /api/quotes` | `UPDATE quotes SET status='EXPIRED' WHERE producer_id=:p AND status='CALCULATED' AND expires_at < :hoy` y después el `SELECT` |
| `GET /api/quotes/{n}` | El mismo `UPDATE`, filtrado por `number` |
| `POST /api/quotes/{n}/policy` | Ver §7.4 |
| `GET /api/policies/{n}` | `UPDATE policies SET status='EXPIRED' WHERE id=:id AND status='ACTIVE' AND end_date < :hoy` |

- `expires_at < hoy` implica que el día de vencimiento todavía es válido (D10).
- Una cotización `EMITTED` nunca pasa a `EXPIRED` (el `UPDATE` solo toca `CALCULATED`).
- Una póliza con `start_date` futura es `ACTIVE` desde la emisión (8.2).

### 7.4. Emitir póliza (E1–E10)

`PolicyService.emit(quoteNumber, producerId, startDate)` — `@Transactional(noRollbackFor = QuoteExpiredException.class)`:

1. `SELECT … FROM quotes WHERE number = :n AND producer_id = :p FOR UPDATE`. Si no hay fila → `QUOTE_NOT_FOUND`.
2. Si `status = EMITTED` → `QUOTE_ALREADY_EMITTED` con el número de la póliza existente (E2).
3. Si `status = EXPIRED`, o `status = CALCULATED` y `expires_at < hoy` → guarda `status = EXPIRED` y lanza `QUOTE_EXPIRED` **sin revertir** el cambio de estado (E3, 8.1).
4. Si `startDate < hoy` o `startDate > hoy + 30 días` → `INVALID_START_DATE` (E4). Los extremos son válidos.
5. `number = NumberSequenceService.next(POL, hoy.getYear())`.
6. Inserta `Policy`: `status = ACTIVE` (E8), `start_date = startDate`, `end_date = startDate.plusYears(1)` (E5, P4), `issued_at = now(clock)`, `issue_date = hoy`.
7. `quote.status = EMITTED`.
8. Devuelve `PolicyDetail` (201).

**Doble emisión (E2):** el `FOR UPDATE` del paso 1 hace que la segunda petición espere a que termine la primera. Cuando entra, ve `EMITTED` y responde 409. Además, la restricción `UNIQUE (quote_id)` funciona como red de seguridad: si se viola, `GlobalExceptionHandler` la traduce a `409 QUOTE_ALREADY_EMITTED`.

No hay aprobación de supervisor (E7).

---

## 8. Manejo de errores

`ErrorCode` es un enum con el código, el status HTTP y el mensaje (02-api §2.3). `BusinessException(ErrorCode, Object... args)` es la única excepción de negocio. Su única subclase es `QuoteExpiredException` (siempre `QUOTE_EXPIRED`), que existe solo para el `noRollbackFor` de §7.4 y se maneja igual que cualquier `BusinessException`. Los mensajes con parámetros (`[mínimo]`, `[número]`) se completan con `args`. Para los errores de campo que se detectan en un service (validación del `QuoteInput`), `BusinessException.validation(fields)` produce un `400 VALIDATION_ERROR` con esos `fields`.

`GlobalExceptionHandler` (`@RestControllerAdvice`):

| Excepción | Respuesta |
| --- | --- |
| `BusinessException` | Status y cuerpo según su `ErrorCode` |
| `MethodArgumentNotValidException`, `ConstraintViolationException`, `MissingServletRequestParameterException` | `400 VALIDATION_ERROR` con `fields` |
| `HttpMessageNotReadableException` (JSON mal formado, tipo incorrecto) | `400 VALIDATION_ERROR`; si se puede identificar el campo, `fields` con `INVALID_VALUE` |
| `MethodArgumentTypeMismatchException` (parámetro con tipo incorrecto, por ejemplo `year=abc`) | `400 VALIDATION_ERROR` con `fields` = el parámetro con `INVALID_VALUE` |
| `NoResourceFoundException` (ruta inexistente) | `404 NOT_FOUND` |
| `HttpRequestMethodNotSupportedException` | `405 METHOD_NOT_ALLOWED` |
| `HttpMediaTypeNotSupportedException` (`Content-Type` distinto de JSON) | `415 UNSUPPORTED_MEDIA_TYPE` |
| `DataIntegrityViolationException` sobre `policies.quote_id` | `409 QUOTE_ALREADY_EMITTED` |
| Cualquier otra | `500 INTERNAL_ERROR` + log `ERROR` con stack trace |

`MoneyFormatter.thousands(BigDecimal)` formatea `8640000.00` como `8.640.000`, para el mensaje de S5.

---

## 9. Tests

| Tipo | Herramientas | Qué cubre |
| --- | --- | --- |
| Unitario | JUnit 5 + AssertJ, `@ParameterizedTest` | `PremiumCalculator`, `ValuationCalculator`, `DocumentValidator`, tablas de factores por edad y antigüedad, fin de póliza |
| API | `@SpringBootTest` + MockMvc + Testcontainers `postgres:16` + `MutableClock` | Todos los criterios de nivel API de [06-criterios-de-aceptacion.md](06-criterios-de-aceptacion.md) |

Reglas:

- **Cada test lleva el ID del criterio** en `@DisplayName("CA-CALC-01 — Ejemplo 1 del manual")`. Un criterio puede tener más de un test, pero ningún criterio de nivel UNIT o API puede quedar sin test.
- Un solo contenedor PostgreSQL por ejecución (patrón *singleton container*). Flyway aplica `db/migration` y `db/testdata`.
- Antes de cada test de API: `TRUNCATE policies, quotes, number_sequences RESTART IDENTITY CASCADE` y reloj en `2026-11-20T10:00:00-03:00`.
- Los tests que modifican tarifas (CA-COT-03) las restauran en `@AfterEach`.
- Los tests de concurrencia (CA-COT-08, CA-EMI-06) usan un `ExecutorService` con un `CountDownLatch` para lanzar las peticiones al mismo tiempo.
- `mvn verify` ejecuta todo. La etapa está terminada cuando pasan todos los criterios.
