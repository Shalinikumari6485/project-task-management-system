# Workboard — Project & Task Management

Workboard is a responsive React/Vite workspace backed by a Spring Boot REST API and MySQL. Authenticated pages use Axios/JWT and read live projects, tasks, deadline and dashboard aggregates from the API; search, filters and pagination are server-side. Features include project/task CRUD, task comments and attachments, a task board, reports, team directory, profile view and admin audit log.

## Requirements

- Java 17 or newer
- Node.js 20 or newer and npm
- MySQL 8.0+ for the native backend setup, or Docker Compose

## Run with Docker Compose

From the repository root:

```sh
cp .env.example .env
# Change local passwords and JWT_SECRET for your environment.
docker compose up --build
```

Open the frontend at `http://localhost:5173`, API at `http://localhost:8080/api/v1`, Swagger UI at `http://localhost:8080/swagger-ui.html`, and OpenAPI JSON at `http://localhost:8080/api-docs`. `docker compose down` stops the stack. `docker compose down -v` also deletes its MySQL and upload volumes.

The compose file initializes the database with Flyway and mounts named volumes for MySQL data and task uploads. Docker Engine/Compose is required; the audit environment did not provide Docker, so container startup was not executed here.

## Run natively

1. Start MySQL and create a database/user matching `.env.example`.
2. Configure the API environment variables in `.env` or your shell. Set `DB_URL` to the reachable MySQL JDBC URL and set a unique `JWT_SECRET` of at least 32 bytes.
3. Start the API:

   ```sh
   cd backend
   ./mvnw spring-boot:run
   ```

4. In a second terminal, install dependencies and start Vite:

   ```sh
   cd frontend
   npm ci
   # Optional when the API is not at the default http://localhost:8080/api/v1:
   export VITE_API_URL=http://localhost:8080/api/v1
   npm run dev
   ```

## Authentication and roles

`POST /api/v1/auth/register` creates a Team Member account; the role submitted by a public caller is ignored. `POST /api/v1/auth/login` returns a JWT. The frontend stores the token in local storage and sends it as a Bearer token; `GET /api/v1/me` hydrates the authenticated profile. There is no demo-login bypass in the UI.

When `DEMO_SEED=true` and the users table is empty, the API creates local development-only users: `admin@workboard.local`, `maya@workboard.local`, `leo@workboard.local`, `priya@workboard.local`, and `noah@workboard.local`. Their shared password is `WorkboardDemo!2026`. Set `DEMO_SEED=false` outside a disposable local environment and never deploy these accounts or the fallback development JWT key. Set a unique random JWT key and real database credentials through a secrets manager.

Admins can manage organization roles and access the audit log. Admins and project managers can list the organization directory; project managers can only manage projects they own. Members can access projects they belong to and update tasks assigned to them under the API's role rules. Profile information is read-only because no profile-update endpoint is implemented.

## API, schema, and tools

All endpoints use `/api/v1`. Key route groups:

- Auth/profile: `/auth/register`, `/auth/login`, `/me`
- Directory/roles: `GET /users`, `PATCH /users/{id}/role`
- Projects: `/projects`, `/projects/{id}`, `/projects/{id}/members`
- Tasks: `/tasks`, `/tasks/{id}`, `/tasks/{id}/comments`, `/tasks/{id}/attachments`; attachment download: `/tasks/attachments/{attachmentId}/download`
- Workspace data: `/dashboard`; Admin-only audit page: `/audit`

Project/task lists return `{content,page,size,totalElements,totalPages,last}` and accept `page`, `size`, `q`, and applicable status/project/assignee/priority filters. Swagger/OpenAPI is served at `/swagger-ui.html` and `/api-docs`. Import `docs/Workboard.postman_collection.json` into Postman. The versioned MySQL schema is `backend/src/main/resources/db/migration/V1__initial_schema.sql`; the entity relationship diagram is `docs/ER-DIAGRAM.md`.

## Build and test

```sh
cd backend && ./mvnw clean test package
cd ../frontend && npm ci && npm run build
```

The H2-backed Spring integration tests exercise health/authentication/JWT, public registration's role restriction, authorization, project/task create-read-update-delete, task comments, search/pagination response envelopes, dashboard aggregates, and persisted state between HTTP requests. Mockito/JUnit tests cover security helpers. The frontend has a production-build check; no dedicated frontend unit-test runner is configured. Browser smoke screenshots were rendered at 390×844 and 1365×900. MySQL persistence and Docker Compose startup were not exercised in the audit environment.

## Storage and production notes

Flyway owns schema changes; Hibernate validates the schema rather than mutating it. Attachments are limited to 10 MB and stored outside the database under `UPLOAD_DIR`; for multi-instance production, use private object storage and define backup/retention. Configure CORS to explicit frontend origins. Do not expose local Compose passwords or the development JWT fallback to the internet.
