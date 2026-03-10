# Coupon Service

A small Spring Boot + Kotlin REST API for creating, viewing, and applying country-restricted coupons.

## Features

- create a coupon with a usage limit,
- fetch coupon details by code,
- apply a coupon for a specific user,
- enforce a global maximum usage count,
- prevent the same user from redeeming the same coupon twice,
- restrict coupon usage by country resolved from client IP,
- handle concurrent usage safely at the database level,
- expose OpenAPI / Swagger UI for quick exploration.

## Tech Stack

- Kotlin
- Spring Boot
- Spring Web MVC
- Spring Data JPA
- H2 database
- Gradle Kotlin DSL
- JUnit 5 + Mockito

## How It Works

Each coupon has:

- a `code`,
- a `maxUsages` limit,
- a `currentUsages` counter,
- a target `country`.

When a client applies a coupon:

1. the coupon is loaded by normalized code,
2. the client IP is resolved from `X-Forwarded-For` or `remoteAddr`,
3. the country is resolved from the configured geolocation service,
4. the system verifies that the resolved country matches the coupon country,
5. the user redemption is saved,
6. the usage counter is incremented only if capacity is still available.

If the usage limit has already been reached, the temporary redemption is rolled back and the API returns a conflict error.

## API

The full API contract is available in:

- `openapi.yaml`
- `http://localhost:8080/v3/api-docs`
- `http://localhost:8080/swagger-ui.html`

Main endpoints:

- `POST /api/coupons`
- `GET /api/coupons/{code}`
- `POST /api/coupons/{code}/apply`

For request/response details, status codes, and examples, use the OpenAPI file or Swagger UI.

## Validation Rules

### Create coupon

- `code` must not be blank,
- `maxUsages` must be at least `1`,
- `country` must be a 2-letter country code.

### Apply coupon

- `userId` must not be blank.

## Error Handling

Errors are returned as JSON in the following shape:

```json
{
  "timestamp": "2026-03-09T10:15:30Z",
  "status": 409,
  "error": "Conflict",
  "code": "COUPON_ALREADY_REDEEMED_BY_USER",
  "message": "User 'user-1' has already redeemed coupon 'CODE2026'"
}
```

Common error codes:

- `COUPON_ALREADY_EXISTS`
- `COUPON_NOT_FOUND`
- `COUPON_USAGE_LIMIT_REACHED`
- `COUPON_COUNTRY_MISMATCH`
- `COUPON_ALREADY_REDEEMED_BY_USER`
- `COUNTRY_RESOLUTION_FAILED`
- `VALIDATION_ERROR`
- `BAD_REQUEST`

## Geolocation

The application supports two geolocation modes.

### 1. Fallback mode (default)

Used by default in local development and tests.

Configuration:

```yaml
app:
  geo:
    enabled: false
    fallback-country: PL
```

In this mode, every request resolves to the configured fallback country.

### 2. External IP-based mode

Enable real IP-based country resolution:

```yaml
app:
  geo:
    enabled: true
    provider-url: https://ipwho.is
```

When enabled, the application calls the configured provider and maps the returned country code to the internal enum.

Supported country codes in the application:

- `PL`
- `DE`
- `FR`
- `ES`
- `IT`
- `GB`
- `US`
- `CA`

## Trade-offs / Design Decisions

- **Why H2?** It keeps the project easy to run and review, with no external setup required.
- **Why fallback geolocation by default?** It makes local development and tests predictable, without depending on an external provider.
- **Why direct database update for coupon usage?** It keeps the concurrency path simple and helps avoid race conditions.
- **Why use `X-Forwarded-For`?** In real deployments the app may sit behind a proxy, so `remoteAddr` is not always the real client IP.
- **Why no DDD or hexagonal architecture?** For a problem this small, I preferred a simple and readable service-oriented structure. I wanted the solution to stay easy to follow, without introducing architectural layers that would add more ceremony than value here.
- **What would change in production?** I would switch to PostgreSQL, add trusted proxy/header handling, harden the external geolocation call, and move quality checks into CI.

For concurrency, the main risk is that multiple requests could redeem the same coupon at nearly the same time and push usage above the configured limit. To keep that path small and easy to reason about, I chose a database-level `increment if available` update and treat the redemption row as temporary until the usage counter is successfully increased. If the counter update fails because capacity is already exhausted, the freshly inserted redemption is deleted in the same transaction. This is a deliberate trade-off: it avoids a heavier locking model while still keeping the concurrent redemption flow safe for the scope of this assignment.

## Production Notes

- External geolocation should have proper timeouts and ideally retry / circuit breaker protection.
- Forwarded headers should only be trusted behind a known proxy or load balancer.
- H2 is fine for the assignment, but PostgreSQL would be the better production choice.
- Formatter and coverage checks should run in CI, not only locally.

## Local Run

Start the application:

```powershell
.\gradlew.bat bootRun
```

The default application configuration uses an in-memory H2 database.

## Testing

Run all tests:

```powershell
.\gradlew.bat test
```

Run a single test class:

```powershell
.\gradlew.bat test --tests "*CouponServiceTest"
```

Current test coverage includes:

- unit tests for `CouponService`,
- unit tests for geolocation services,
- Spring context tests for geolocation bean selection,
- HTTP integration tests for the full coupon flow,
- multithreaded integration tests that apply coupons concurrently to verify correct behavior under concurrent load and validate the optimistic-lock / safe update path.

## API Documentation

After starting the application, OpenAPI docs are available at:

- `http://localhost:8080/swagger-ui.html`
- `http://localhost:8080/v3/api-docs`

A static OpenAPI file is also included in the repository:

- `openapi.yaml`

You can import either:

- the local `openapi.yaml` file, or
- the running `/v3/api-docs` endpoint

into Postman.

## Project Notes

- Coupon codes are normalized before lookup.
- User IDs are trimmed before redemption is stored.
- The application prefers `X-Forwarded-For` over `remoteAddr` when resolving client IP.
- Concurrency safety for coupon usage is enforced at the repository / database update level.
- The project currently uses H2 in-memory storage by default.
