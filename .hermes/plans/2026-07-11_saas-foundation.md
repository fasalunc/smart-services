# Smart-Services SaaS Foundation — Implementation Plan

> **For Hermes:** Execute task-by-task. Backend is Spring Boot 3.2.5 (Java 17) + JPA; frontend is React 18 (CRA). Sandbox has Node 20 but no JDK/Maven/Docker preinstalled (installing JDK17+Maven in background; Docker not available — Dockerfile written but not run here).

**Goal:** Turn the demo chatbot into a production-leaning SaaS foundation: real LLM + Maps integration with mocks, auth with roles, a booking/request flow, ratings, an admin area, Postgres support, CORS, tests, and containerization.

**Architecture:** Spring Boot REST API (JWT auth, role-based) backed by JPA with an H2 dev profile and a Postgres production profile. The React SPA talks to the API via proxy (dev) / configured base URL (prod). All external services (OpenAI, Google Maps) are env-driven with graceful mock fallbacks so the app runs with zero keys.

**Tech Stack:** Java 17, Spring Boot 3.2.5, Spring Security + jjwt (JWT), Spring Data JPA, H2 (dev) / PostgreSQL (prod), Maven; React 18, axios. Docker + docker-compose.

**Sandbox constraints (verify honestly):** Node 20 present → frontend `npm run build` will be verified. JDK/Maven installing in background → backend `mvn compile`/`mvn test` attempted after install. Docker absent → images NOT built/run here; Dockerfile + compose provided for the user's machine.

**USER ADDITION (resource limits):** Make the whole stack fully dockerized and ALWAYS resource-limited. docker-compose is the primary run path. Three services — `postgres`, `backend`, `frontend` — each with `mem_limit` + `cpus` (universally honored by both `docker-compose` v1 and `docker compose` v2). Backend JVM tuned with `JAVA_OPTS=-XX:MaxRAMPercentage=75.0` so it stays inside its container limit. Frontend served by nginx:alpine (static build), NOT the CRA dev server, so it's lightweight and cappable.

---

## Phase A — Fix the foundations (no new features)

### Task 1: Professional model — add `phone` + `ratingAverage`/`ratingCount`
- Modify: `backend/src/main/java/com/demo/chatbot/model/Professional.java`
  - Add `private String phone;` with getters/setters and constructor param.
  - Add `private double ratingAverage;` and `private int ratingCount;` (0 by default).
- Modify: `ProfessionalRepository` query unchanged; `findByServiceTypeAndLocation` uses city match.
- Modify: `data.sql` to include phones; update `findProfessionals` controller response to put real `pro.phone` instead of `"N/A"`.
- Verify: `mvn test` on a small unit test for model defaults (ratingAverage=0).

### Task 2: Fix OpenAI integration (Chat Completions, env key, mock, errors)
- Modify: `ChatbotController.callOpenAI(...)` → replace legacy `/v1/completions` + `text-davinci-003` with `https://api.openai.com/v1/chat/completions`, model from `${openai.model:gpt-4o-mini}`, messages array, parse `choices[0].message.content`.
- Behavior: if `mock.openai=true` OR key == `YOUR_OPENAI_API_KEY` OR exception → fall back to mock (substring match) and log a WARN. Never silently swallow.
- Externalize: `application.properties` → `openai.api.key`, `openai.model`, `mock.openai` (default true).
- Verify: unit test `callOpenAI` returns mock match when mock enabled; HTTP path compiles.

### Task 3: Google Maps — real geocode via env key + mock fallback
- Create: `backend/src/main/java/com/demo/chatbot/service/GeocodingService.java`
  - `String resolveName(Double lat, Double lng, String city)`: if `maps.api.key` present & not placeholder → call `https://maps.googleapis.com/maps/api/geocode/json`; else return mock lookup (reuse frontend mock tables server-side) or `Mocked: <input>`.
- Wire into `ChatbotController.findProfessionals` so location name resolution is server-side too (frontend still may mock).
- Externalize `maps.api.key`, `mock.maps` (default true).
- Verify: unit test mock path returns expected city name.

### Task 4: CORS + profile config
- Create: `backend/src/main/java/com/demo/chatbot/config/SecurityConfig.java` (placeholder for Task 6, but enable CORS now) OR add CORS in `WebConfig`. For now, add permissive dev CORS bean (locked down in Task 6).
- Create `application-postgres.properties`: PostgreSQL datasource, `ddl-auto=update`, JPA dialect.
- Modify `application.properties`: add `spring.profiles.active=dev` note; keep H2 for default.

---

## Phase B — Auth (JWT, roles)

### Task 5: User entity + roles + password hashing
- Create: `model/AppUser.java` (id, email unique, passwordHash, role enum CUSTOMER/PROFESSIONAL/ADMIN, createdAt).
- Create: `repository/AppUserRepository.java` (`findByEmail`).
- Create: `service/AuthService.java` (register, login, BCrypt hashing, JWT issue/validate using jjwt).
- Add dependency in `pom.xml`: `spring-boot-starter-security`, `jjwt` (0.12.x), `java-jwt` not needed.
- Test: `AuthService` hash+match unit test.

### Task 6: Security config + JWT filter + auth endpoints
- Create: `config/SecurityConfig.java` — permit `/api/auth/**`, `/api/extractServiceType`, `/api/findProfessionals` (public discovery), require auth for bookings/ratings/admin; stateless, CORS restricted to configured origins.
- Create: `config/JwtAuthFilter.java` — extract Bearer token, set SecurityContext.
- Create: `controller/AuthController.java` — `POST /api/auth/register` (body: email, password, role, optional proId), `POST /api/auth/login` → returns `{token, role, userId}`.
- Test: integration test register→login→call protected endpoint 401 without token, 200 with token.

### Task 7: Link professionals to user accounts
- Modify `Professional` to add `appUser` relation (nullable) so a professional can log in. Seed one pro user for demo.

---

## Phase C — Booking / request flow

### Task 8: Booking entity + repo + service + endpoints
- Create: `model/Booking.java` (id, customerId, professionalId, serviceType, lat, lng, locationName, status ENUM REQUESTED/ACCEPTED/COMPLETED/CANCELLED, createdAt, note).
- Create: `repository/BookingRepository.java` (`findByCustomerId`, `findByProfessionalId`).
- Create: `service/BookingService.java` (create, listForCustomer, listForProfessional, updateStatus).
- Create: `controller/BookingController.java` (auth required):
  - `POST /api/bookings` (customer requests a pro found via search)
  - `GET /api/bookings/me` (customer)
  - `GET /api/bookings/professional/me` (professional)
  - `PATCH /api/bookings/{id}/status` (professional or admin)
- Test: create booking, list, status update (integration).

---

## Phase D — Ratings

### Task 9: Rating entity + endpoints + aggregate
- Create: `model/Rating.java` (id, bookingId, professionalId, customerId, stars 1-5, comment, createdAt).
- Create: `repository/RatingRepository.java` (`findByProfessionalId`, avg via JPQL `@Query`).
- Modify `ProfessionalService`/`ProfessionalRepository`: after a rating, recompute `ratingAverage`/`ratingCount` on the Professional (or compute on read). Simpler: compute aggregate in RatingService and expose via `GET /api/professionals/{id}/rating`.
- Create: `controller/RatingController.java`: `POST /api/ratings` (customer, after completed booking), `GET /api/ratings/professional/{proId}`.
- Test: submit rating, aggregate reflects new average.

---

## Phase E — Admin + containerization + tests + docs

### Task 10: Admin endpoints
- Create: `controller/AdminController.java` (ADMIN only):
  - `GET /api/admin/professionals` (list), `POST /api/admin/professionals` (create), `PATCH /api/admin/professionals/{id}` (edit/availability), `DELETE /api/admin/professionals/{id}`.
  - `GET /api/admin/bookings`, `GET /api/admin/users`.
- Test: non-admin gets 403.

### Task 11: Tests + Docker
- Add `src/test` unit tests for: `ProfessionalService.findNearest` (Haversine ordering), `GeocodingService` mock, `AuthService` hash, `BookingService` flow.
- Create: `backend/Dockerfile` (multi-stage: maven build → jre run, expose 8080, profile via env).
- Create: `docker-compose.yml` at repo root: `postgres` (env) + `backend` (depends_on, SPRING_PROFILES_ACTIVE=postgres, env) + (optional) `frontend` build/serve. Keep frontend note since CRA.
- Create: `.env.example` documenting all keys: `OPENAI_API_KEY`, `OPENAI_MODEL`, `GOOGLE_MAPS_API_KEY`, `JWT_SECRET`, `SPRING_PROFILES_ACTIVE`, `DB_*`.

### Task 12: Frontend — auth + bookings + ratings + admin + real phone
- Modify `chatbot_frontend/src/App.js` + add `src/auth.js`, `src/api.js`:
  - Login/Register UI (modal), store JWT in memory + localStorage, attach `Authorization: Bearer` to axios (via interceptor in `api.js`).
  - "Book" button on a found professional → `POST /api/bookings`.
  - "My Bookings" view (customer) + "Incoming Requests" (professional) with status buttons.
  - After completed → "Rate" → `POST /api/ratings`.
  - Show real `pro.phone` instead of "N/A".
  - Simple Admin panel (if role ADMIN): list/create/edit/delete professionals, view bookings/users.
  - Keep mock Google Maps behavior (config.json) for frontend geolocation display; backend resolves name server-side.
- Verify: `npm install` + `npm run build` succeeds (compile check).

### Task 13: README + commit
- Rewrite README with: run with mocks (zero keys), run with real keys, run via docker-compose (Postgres), env var table, API endpoint summary, roles.
- Commit all changes on `master` (do NOT touch empty `main`); create a feature branch `feat/saas-foundation` and commit there, then note push is the user's call.

---

## Files likely to change (summary)
Backend (new): AppUser, AppUserRepository, AuthService, SecurityConfig, JwtAuthFilter, AuthController, GeocodingService, Booking(+repo+service+controller), Rating(+repo+service+controller), AdminController, Dockerfile, application-postgres.properties, tests.
Backend (modified): Professional, ProfessionalService, ServiceTypeService(unchanged), ChatbotController, application.properties, pom.xml, data.sql.
Frontend (modified): App.js, package.json(proxy ok), public/config.json, new src/api.js, src/auth.js, components for auth/booking/admin.
Root: docker-compose.yml, .env.example, README.md.

## Verification matrix (what will actually be checked here)
- [x] Frontend: `npm install` + `npm run build` (Node 20 available).
- [ ] Backend: `mvn compile` + `mvn test` (pending JDK/Maven install in background).
- [ ] Docker images: NOT built here (no Docker daemon). User runs `docker compose up`.
- Honest report at end of what passed vs. what needs the user's machine.
