
# Chatbot Demo (Spring Boot + React)

This is a lightweight demo showing a chatbot frontend (React) calling a Spring Boot backend that returns nearest available professionals from an in-memory H2 database.

## Run locally (backend + frontend)

### Backend (requires Java 11+ and Maven)
```bash
cd backend
mvn spring-boot:run
```
Backend will start on http://localhost:8080 and H2 console at http://localhost:8080/h2-console (JDBC URL: jdbc:h2:mem:chatbotdb).

### Frontend (requires Node 16+)
```bash
cd frontend
npm install
npm start
```
Frontend runs at http://localhost:3000 and proxies API calls to the backend (see package.json proxy).

## Demo flow
1. Type a service (e.g., `plumber`)
2. When prompted, provide a location (e.g., `Indiranagar` or `12.9719,77.6412`)
3. Bot responds with nearest available professional.

## Notes for client integration
- This demo uses Spring Boot + H2 for quick setup. For real integration with a Django backend, expose an endpoint `/api/findProfessionals?serviceType=...&lat=...&lng=...` returning the same JSON shape.
- For production, replace H2 with Postgres/MySQL and secure the API.
