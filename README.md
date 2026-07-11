# Smart-Services — SaaS Platform

A modular platform for discovering and booking local service professionals
(plumbers, electricians, carpenters, etc.) via a chatbot interface. This repo
now contains a **production-leaning SaaS foundation**: JWT auth with roles,
a booking/request flow, ratings, an admin area, Postgres support, and full
Dockerization with hard resource limits.

## Stack
- **Backend:** Spring Boot 3.2 (Java 21), Spring Security + JWT (jjwt), Spring Data JPA
- **DB:** H2 (local dev) / PostgreSQL (prod, via `postgres` profile)
- **Frontend:** React 18 (Create React App) chatbot SPA
- **External integrations (all optional):** OpenAI (service-type extraction),
  Google Maps (geocoding) — both fall back to mocks when no key is set.

## Quick start (zero keys, mocks)
```bash
# Backend (needs Java 21 + Maven)
cd backend
mvn spring-boot:run          # http://localhost:8080  (H2 in-memory, mock OpenAI/Maps)

# Frontend (needs Node 16+)
cd chatbot_frontend
npm install
npm start                    # http://localhost:3000
```
The SPA calls the backend directly via `REACT_APP_API_BASE` (see `chatbot_frontend/.env`
or set the env var). Default dev value points at `http://localhost:8080`.

## Run with Docker (recommended — resource limited)
```bash
cp .env.example .env         # edit secrets/keys as needed
docker compose up --build
```
Services and their hard caps (always enforced):
| Service   | mem_limit | cpus |
|-----------|-----------|------|
| postgres  | 256m      | 0.5  |
| backend   | 512m      | 1.0  |
| frontend  | 128m      | 0.5  |

The backend JVM is tuned with `-XX:MaxRAMPercentage=75.0` so it stays inside
its 512m container. The frontend is served as a static build by nginx (not the
CRA dev server).

Frontend: http://localhost  •  Backend API: http://localhost:8080  •  H2 console: http://localhost:8080/h2-console

## Using real keys
In `.env`:
- `OPENAI_API_KEY=sk-...` and `MOCK_OPENAI=false` → real service-type extraction.
- `GOOGLE_MAPS_API_KEY=...` and `MOCK_MAPS=false` → real geocoding.
- `JWT_SECRET` → set a long random string in any non-dev deployment.

## Demo accounts (seeded automatically)
On first `docker compose up` (fresh Postgres volume) — or on every H2 dev boot —
the database is seeded with test data: 12 professionals across Bengaluru,
3 demo users, sample bookings and ratings.

| Email                 | Password      | Role        | Notes                                  |
|-----------------------|---------------|-------------|----------------------------------------|
| `admin@smart.test`    | `password123` | ADMIN       |                                        |
| `pro@smart.test`      | `password123` | PROFESSIONAL| linked to "Leela" (carpenter)          |
| `customer@smart.test`| `password123` | CUSTOMER    | has sample bookings + a rating         |

Try: log in as the customer → ask the bot for "plumber" → share a Bengaluru
location → book a pro → after a pro marks it COMPLETED, rate them. Or log in as
the pro to accept/incoming requests, or as admin to manage professionals.

## Database seeding notes
- **H2 (dev):** Spring runs `data.sql` on every boot (ephemeral DB, so no
  duplicates). Great for quick local testing.
- **Postgres (prod profile):** the `postgres` service mounts `./postgres/` into
  `/docker-entrypoint-initdb.d`. The container runs `schema.sql` then `seed.sql`
  **once**, on first volume creation only. Both are idempotent
  (`IF NOT EXISTS` / `ON CONFLICT DO NOTHING`), so re-running is safe.
  To wipe and reseed: `docker compose down -v && docker compose up --build`.
  Hibernate uses `ddl-auto=none` against this managed schema.

## Roles & API summary
Register at `POST /api/auth/register` (body: `email`, `password`, `role`
= CUSTOMER | PROFESSIONAL | ADMIN). Login at `POST /api/auth/login` returns a
JWT — send it as `Authorization: Bearer <token>`.

Public (no auth):
- `POST /api/extractServiceType` — parse free-text → known service type
- `GET  /api/findProfessionals?serviceType=&lat=&lng=` (or `&city=`)
- `GET  /api/professionals`, `GET /api/professionals/{id}/rating`

Customer (auth):
- `POST /api/bookings`, `GET /api/bookings/me`
- `POST /api/ratings` (after a completed booking)

Professional (auth):
- `GET /api/bookings/professional/me`
- `PATCH /api/bookings/{id}/status` (REQUESTED→ACCEPTED→COMPLETED/CANCELLED)

Admin (auth, role ADMIN):
- `GET/POST /api/admin/professionals`, `PATCH /api/admin/professionals/{id}`,
  `DELETE /api/admin/professionals/{id}`
- `GET /api/admin/bookings`, `GET /api/admin/users`

## Development notes
- `mvn test` runs unit + integration tests (auth → booking → rating flow).
- Secrets are env-driven; nothing is committed. Default dev `JWT_SECRET` is
  unsafe — change it for any real deployment.
- The old empty `main` branch is unused; work happens on `master` /
  `feat/*` branches.
