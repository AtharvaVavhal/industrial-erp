# Industrial ERP - Master Management

Standalone MVP: Item, Customer and Supplier masters, Item-Customer and Item-Supplier mapping, Dashboard.
Requirements: `docs/REQUIREMENTS.md`. Plan and API: `docs/IMPLEMENTATION_PLAN.md`. Source: `docs/problem-statement.docx`.

## Stack (fixed)
- Backend: Java 17, Spring Boot 4.2.0, Spring Data JPA, Flyway, Maven Wrapper, springdoc 3.2.1
- Database: MySQL (developed against 9.6)
- Frontend: React 19, TypeScript 7, Vite 8, Tailwind CSS 4, React Router
- REST + Swagger/OpenAPI

## Permanent requirements
- Layers: controller -> service -> repository. Controllers never expose entities; use request/response DTOs.
- Item, customer and supplier codes are unique (database constraint).
- Both mappings are mandatory. Many-to-many goes through dedicated mapping tables with
  database-level unique constraints and foreign keys.
- Writes are transactional; an item and its mappings save atomically.
- Centralized exception handling (`@RestControllerAdvice`) with a consistent error body.
- Database configuration comes from the environment. No credentials in source control.
- Never present mock data as database data. No sample masters in migrations.
- No field from the problem statement may be silently dropped; deviations go in `docs/REQUIREMENTS.md`.
- No Docker, microservices or authentication unless asked.
- Applied migrations are immutable; schema changes are new `V<n>__*.sql` files.
- Work in phases; do not start the next phase until told.

## Commands
- DB setup (once, interactive terminal): `./scripts/setup-db.sh`
- Backend: `cd backend && ./mvnw spring-boot:run` -> http://localhost:8080/swagger-ui.html
- Backend tests (need the DB): `cd backend && ./mvnw test`
- Frontend: `cd frontend && npm run dev` -> http://localhost:5173 (`/api` proxies to :8080)
- Frontend checks: `npm run build && npm run lint`
