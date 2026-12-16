# EventZone - Event Ticket Booking

FSE Java Capstone Project - **Team 59**

EventZone lets attendees browse events and book tickets, organisers create and manage events,
and admins manage event categories.

**Team:** Kush Yadav (Lead), Sandeep Kumar, Sneha Gajendra Patil, Anjana Shivani Reddy Jatprol

---

## Tech Stack

| Part     | Technology                                              |
|----------|---------------------------------------------------------|
| Frontend | React 19 + TypeScript, Vite, React Router, Axios        |
| Backend  | Java 17+, Spring Boot 3.5, Spring Data JPA, Validation  |
| Database | H2 (dev, in-memory), PostgreSQL (prod)                  |
| Auth     | JWT (Sprint 2)                                          |
| Testing  | JUnit 5, Mockito, MockMvc, JaCoCo, Vitest, Testing Library |
| API docs | Swagger UI (springdoc), Postman collection              |

## Project Structure

```
backend/     Spring Boot API   (controller -> service -> repository -> entity, dto, exception, config)
frontend/    React app         (pages, components, context, hooks, services, types)
postman/     Postman collection - add every new API here
docs/        ER diagram and other notes
```

### Frontend pages are grouped by role

```
frontend/src/pages/
  public/      anyone        Home, Event Detail, Login, Register, Not Found
  attendee/    ATTENDEE      My Bookings
  organiser/   ORGANISER     Dashboard, Create/Edit Event
  admin/       ADMIN         Admin Panel
```

Protected routes are wrapped in `RequireRole` (`src/components/RequireRole.tsx`):
guests go to `/login`, wrong role goes to `/`. The backend must **also** check the role on every protected API.

## Prerequisites

- **Java 17 or newer**
- **Node.js 22 or 24 (LTS)**. Node 23 is not supported by the test tools.
- Git
- Maven is **not** needed - use the included wrapper (`mvnw`).

## Run Order

1. **Backend** (uses H2 automatically, nothing to install)
   ```bash
   cd backend
   ./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
   ```
   - API: http://localhost:8080/api/health
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:eventzone`, user `sa`, no password)

2. **Frontend**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   - App: http://localhost:5173

### Using PostgreSQL instead of H2

Create the database and tables once (scripts in `backend/src/main/resources/db/`):

```bash
psql -U postgres -c "CREATE DATABASE eventzone;"
psql -U postgres -d eventzone -f backend/src/main/resources/db/schema.sql
psql -U postgres -d eventzone -f backend/src/main/resources/db/seed.sql   # optional sample data
```

The `prod` profile uses `ddl-auto: validate`: Hibernate checks the entities match these tables and never changes them.

```bash
# set DB_URL, DB_USERNAME, DB_PASSWORD, then:
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

## Tests

```bash
cd backend && ./mvnw test        # coverage report: backend/target/site/jacoco/index.html  (goal: 60%+)
cd frontend && npm test
cd frontend && npm run lint
```

## Seed Data

Loaded from `backend/src/main/resources/data.sql` on startup (dev profile only). _To be added in US-05._

| Role      | Email               | Password |
|-----------|---------------------|----------|
| _TBD_     |                     |          |

## API List

All errors use one format:

```json
{ "timestamp": "2026-12-09T10:00:00Z", "path": "/api/...", "error": "VALIDATION_ERROR", "message": "Field is required" }
```

| Method | Endpoint             | Who      | Status |
|--------|----------------------|----------|--------|
| GET    | /api/health          | Anyone   | Done   |
| GET    | /api/events          | Anyone   | Sprint 1 |
| GET    | /api/events/{id}     | Anyone   | Sprint 1 |
| GET    | /api/categories      | Anyone   | Sprint 1 |
| GET    | /api/organiser/events | Organiser | Done (my events + booking totals per ticket category) |
| GET    | /api/organiser/events/{id} | Organiser owner / Admin | Done |
| POST   | /api/events          | Organiser | Done |
| PUT    | /api/events/{id}     | Organiser owner / Admin | Done |
| DELETE | /api/events/{id}     | Organiser owner / Admin | Done (409 if it has bookings) |
| GET    | /api/organiser/events/{id}/ticket-categories | Organiser owner | Done |
| POST   | /api/events/{id}/ticket-categories | Organiser owner | Done |
| PUT    | /api/ticket-categories/{id} | Organiser owner | Done (capacity can't go below booked seats) |
| DELETE | /api/ticket-categories/{id} | Organiser owner | Done (409 if it has bookings) |

> **Temporary auth:** until JWT is added, protected APIs read the caller from the `X-User-Id` header
> (a `users.id`). Only `CurrentUserService` needs changing when JWT lands.

## Git Workflow

- `main` is always stable. **Never push directly to `main`.**
- Create a branch per story: `feature/US-06-event-list-api`
- Open a Pull Request, get **1 approval**, then merge.
- Commit messages: `US-06: add event list API`

## Definition of Done

- Code compiles; backend unit tests pass
- Tested manually (Postman + browser)
- No critical lint / TypeScript errors
- README / Postman collection updated if needed
- Peer review done; merged to `main`

## Constraints & Trade-offs

- **H2 for dev, PostgreSQL for prod:** H2 needs no setup, so everyone can start quickly. Data resets on restart.
- **JWT vs session:** _to be documented in Sprint 2._

## AI Prompts Used

Add every useful AI prompt here (counts for 10% of the evaluation).

| Who | Tool | Prompt (short) | Used for |
|-----|------|----------------|----------|
|     |      |                |          |

## Troubleshooting

**`PKIX path building failed` (Maven) or `unable to get local issuer certificate` (npm) on the office network**

The office network inspects HTTPS, so Java and Node don't trust its certificate. On Windows:

```powershell
# Maven: use the Windows certificate store
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStoreType=Windows-ROOT"
```

For npm, ask IT for the company root certificate (`.pem`) and run
`$env:NODE_EXTRA_CA_CERTS = "C:\path\to\company-root.pem"` before `npm install`.
