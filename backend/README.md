# 3MB Events — Backend API

Spring Boot 4 / Java 21 REST API for the 3MB Events Angular frontend.  
Contract: [`docs/frontend-api-contract.md`](docs/frontend-api-contract.md).

## Stack

- Spring Boot Web MVC, Security (JWT + opaque refresh), Data JPA
- PostgreSQL + Flyway
- Springdoc OpenAPI (`/swagger-ui.html`)
- Actuator (`/actuator/health`)

## Quick start (Docker)

1. At the **repository root**, copy and fill secrets: `cp .env.example .env`
2. Start:

```bash
docker compose up -d
```

API: `http://localhost:8080`  
Swagger: `http://localhost:8080/swagger-ui.html`

Compose reads the root `.env` only (never commit that file) and injects vars into the API container.

## Local development

1. Start PostgreSQL (or `docker compose up db -d`).
2. At the repository root, copy env file: `cp .env.example .env` and set at least:
   - `SPRING_DATASOURCE_*`
   - `APP_JWT_SECRET`
   - `APP_TOTP_ENCRYPTION_KEY`
   - `APP_GOOGLE_CLIENT_ID` (for Google Sign-In)
3. Create database `mb_events` (or match `POSTGRES_DB`).
4. Run from `backend/` (Spring loads `../.env` via `spring.config.import`):

```bash
./mvnw spring-boot:run
```

Profile `dev` is active by default when not overridden. Demo accounts (Flyway V2):

| Email | Password | Role |
|-------|----------|------|
| `admin@3mb.com` | `Password123!` | ADMIN |
| `organizer@3mb.com` | `Password123!` | ORGANIZER |

## Environment variables

See [`../.env.example`](../.env.example) at the repository root for the full list. Required for startup:

| Variable | Description |
|----------|-------------|
| `SPRING_DATASOURCE_URL` | JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | DB user |
| `SPRING_DATASOURCE_PASSWORD` | DB password |
| `APP_JWT_SECRET` | HS256 secret (≥ 32 chars) |
| `APP_TOTP_ENCRYPTION_KEY` | Base64 AES key (16/24/32 bytes) |

Optional: `APP_GOOGLE_CLIENT_ID`, `RESEND_*`, `STRIPE_*`, CORS / frontend URLs.

## Connect Angular frontend

1. Set `environment.apiUrl` to `http://localhost:8080/api` (dev).
2. Disable the mock interceptor.
3. Ensure CORS includes `http://localhost:4200` (`APP_CORS_ORIGINS`).
4. Auth header: `Authorization: Bearer <accessToken>` — silent refresh via `POST /api/auth/refresh`.

## Tests

```bash
./mvnw test
```

Integration tests use Testcontainers (Docker required) and test-only secrets in `src/test/resources/application.properties`.

## Production checklist

- Use a strong unique `APP_JWT_SECRET` and `APP_TOTP_ENCRYPTION_KEY`
- Use profile `prod` and managed PostgreSQL
- Set Stripe / Resend keys only via env (never in YAML)
- Terminate TLS at reverse proxy
- Restrict CORS to real frontend origins
- Do not commit `.env` or `application-local.yml`
- Rotate any secret that was ever committed to git history
