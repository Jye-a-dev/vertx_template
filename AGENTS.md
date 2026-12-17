# AGENTS.md — Vert.x 5 + Java 21 Engineering Rules

## 1. Runtime & Architecture
- Target **Java 21 LTS** (`record`, pattern matching, `switch` expressions) and **Eclipse Vert.x 5.2+**.
- Extend `VerticleBase` returning `Future<?>` instead of legacy `AbstractVerticle` (`Promise<Void>`).
- Keep `Application.java` and `MainVerticle.java` thin (bootstrap and middleware/router wiring only).
- Follow **Package-by-Feature** layout:
  - Feature modules live in `modules/<feature>/{controllers,services,dto,models}`.
  - Shared infrastructure lives in `config/` and `common/{dto,exception,handler,openapi}`.
- Never build a monolithic `Main` class with inline route handlers or business logic.

## 2. Contract-First OpenAPI 3.1 & Validation
- Maintain `src/main/resources/openapi.yaml` (OpenAPI `3.1.0`) as the single source of truth for all HTTP endpoints.
- Every new or modified endpoint MUST be declared in `openapi.yaml` with `operationId`, schemas, constraints, and `BearerAuth` security where applicable.
- Wire API routes exclusively via `OpenAPIContract`, `RouterBuilder`, and `RequestValidator` (`ValidatedRequest`).
- Never register raw unvalidated API routes directly on the root `Router` (except `/docs` and `/docs-json`).
- Keep Swagger UI (`/docs`) and OpenAPI JSON (`/docs-json`) functional with `BearerAuth` (`http` bearer JWT).

## 3. DTOs, Serialization & Non-Blocking I/O
- Use immutable Java `record` types for DTOs, domain models, and `ApiResponse<T>` (`success`, `data`, `message`, `timestamp`).
- Configure `JavaTimeModule` via `JsonConfig` on `DatabindCodec` so `Instant` serializes as ISO-8601 strings.
- Never block the Vert.x event loop (`Thread.sleep`, synchronous DB/HTTP calls, blocking file I/O); return `Future<T>` or use `vertx.executeBlocking(...)`.

## 4. Configuration, Security & Logging
- Load environment variables through `EnvConfig` (`.env` via `dotenv-java` + `System.getenv()`) with fail-fast startup validation.
- Never hardcode secrets, credentials, or ports; keep `PORT=3000` in `.env` and `.env.example`.
- Route all errors through `GlobalErrorHandler` returning uniform `ApiResponse.error(...)` JSON without leaking stack traces.
- Keep `RequestIdHandler` (`X-Request-ID` + SLF4J MDC JSON logs), `CorsSetup`, `SecurityHeadersHandler`, and `RateLimitHandler` enabled.

## 5. Forbidden Legacy Patterns & Verification
- Forbidden: `javax.*` imports, Swagger 1/2 annotations, legacy `vertx-web-api-contract`, `System.out.println`, and mutating shared state unsafely.
- Always run `npm run format`, `npm run type-check`, `npm run lint`, and `npm run build` before completing work.
