# 3MB Events

Platform for creating and managing events — Angular frontend + Spring Boot API, packaged as a monorepo.

## Structure

```
3MB EVENTS/
├── backend/          # Spring Boot 4 / Java 21 REST API
├── frontend/         # Angular SPA
├── docker-compose.yml
└── README.md         # this file
```

| Package | Docs |
|---------|------|
| Backend | [`backend/README.md`](backend/README.md) |
| Frontend | [`frontend/README.md`](frontend/README.md) |

## Quick start (Docker)

Runs PostgreSQL, the API, and the web UI together.

1. Copy and fill secrets (never commit `.env`):

```bash
cp backend/.env.example backend/.env
```

2. From the repository root:

```bash
docker compose up --build
```

| Service | URL |
|---------|-----|
| Web UI | http://localhost:8088 |
| API | http://localhost:8080 |
| Swagger | http://localhost:8080/swagger-ui.html |

Compose loads credentials from `backend/.env`.

## Local development

### Backend

```bash
# DB only (optional)
docker compose up db -d

cd backend
cp .env.example .env   # if not already done
./mvnw spring-boot:run
```

API: http://localhost:8080

### Frontend

```bash
cd frontend
npm install
ng serve
```

UI: http://localhost:4200 — point the app at `http://localhost:8080/api` and ensure `APP_CORS_ORIGINS` includes `http://localhost:4200`.

## Demo accounts

Seeded by Flyway (profile `dev`):

| Email | Password | Role |
|-------|----------|------|
| `admin@3mb.com` | `Password123!` | ADMIN |
| `organizer@3mb.com` | `Password123!` | ORGANIZER |
| `participant@3mb.com` | `Password123!` | PARTICIPANT |

## Environment

See [`backend/.env.example`](backend/.env.example) for the full list. At minimum set database credentials, `APP_JWT_SECRET`, and `APP_TOTP_ENCRYPTION_KEY`.
