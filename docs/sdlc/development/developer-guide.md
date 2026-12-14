# Developer Guide

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start status -->
_Up to date._
<!-- sdlc:auto:end status -->

<!-- sdlc:auto:start source -->
Generated from commit `32fc9d4` · model `claude-sonnet-5`
<!-- sdlc:auto:end source -->

<!-- sdlc:auto:start overview -->
This repository holds two generated applications from the Quorq AI SDLC platform for a personal bookshelf app: an Angular 22 frontend (built with Vite and the Analog ahead-of-time compiler plugin) and a Spring Boot 4.1 (Java 21, Maven) backend, with PostgreSQL as the data store. The frontend contains every approved screen but currently runs on seeded sample data rather than live API calls; the backend currently exposes only a health check and has no business logic yet. A typed API client (openapi-fetch) and schema in the frontend are generated from the backend's OpenAPI document via a dedicated script, keeping the two in sync once backend endpoints exist.
<!-- sdlc:auto:end overview -->

<!-- sdlc:auto:start prerequisites -->
- Node.js (for npm, Vite, Angular 22 tooling)
- Java 21
- Maven (or the bundled mvnw wrapper, no separate install needed)
- Docker and Docker Compose (for the local PostgreSQL instance)
<!-- sdlc:auto:end prerequisites -->

<!-- sdlc:auto:start setup -->
1. Clone the repository
2. Copy .env.example to .env and fill in any required values
3. From the repo root, run `docker-compose up -d db` to start a local PostgreSQL 16 instance
4. cd backend && sh mvnw spring-boot:run (starts the Spring Boot API on port 8000 by default)
5. In a separate terminal, cd frontend && npm install
6. npm run dev (starts the Vite dev server for the Angular app)
<!-- sdlc:auto:end setup -->

<!-- sdlc:auto:start run -->
| Name | Command | Description |
|---|---|---|
| frontend dev | `npm run dev` | Starts the Vite/Analog dev server for the Angular frontend |
| frontend build | `npm run build` | Compiles the Angular components ahead of time and bundles the app for production |
| frontend preview | `npm run preview` | Serves the production build locally |
| generate API client | `npm run gen:api` | Runs the backend's OpenApiExport test to produce an OpenAPI document, then regenerates frontend/src/api/schema.ts from it |
| backend run | `sh mvnw spring-boot:run` | Starts the Spring Boot API locally (run from backend/) |
| backend package | `sh mvnw -DskipTests package` | Builds the executable app.jar without running tests (run from backend/) |
| db up | `docker-compose up -d db` | Starts the local PostgreSQL 16 container defined in docker-compose.yml |
<!-- sdlc:auto:end run -->

<!-- sdlc:auto:start structure -->
| Path | Purpose |
|---|---|
| `.devcontainer` | VS Code/devcontainer configuration for a consistent dev environment |
| `.quorq` | Platform metadata, including the handoff.json used by the Quorq AI SDLC platform |
| `backend` | Spring Boot (Java 21, Maven) API service |
| `backend/src` | Backend main and test Java sources, including Application.java, HealthController.java, and tests |
| `backend/docker` | HealthCheck.java used by the Docker image's HEALTHCHECK, since the runtime image has no curl/wget |
| `backend/.mvn` | Maven wrapper configuration |
| `frontend` | Angular 22 app (Vite + Analog) containing all approved screens |
| `frontend/src` | Application source: screens, app shell/routes, shared lib (ui, icons, screen-base), API client/schema, styles |
| `frontend/e2e` | Playwright end-to-end acceptance specs and support helpers |
<!-- sdlc:auto:end structure -->

<!-- sdlc:auto:start conventions -->
- Frontend screens live one component per approved screen under src/screens/, with the navigation shell and route table in src/app.component.ts
- Shared frontend building blocks (directives, components, icons) live in src/lib/ui.ts and src/lib/icons.ts; src/lib/screen-base.ts supplies navigate and brand to every screen
- Frontend API access goes only through the generated typed client in src/api/client.ts (from src/api/schema.ts), never direct fetch calls
- Frontend uses zoneless change detection (provideZonelessChangeDetection) and strict TypeScript settings
- Frontend tests are colocated: Vitest specs sit beside the component they test (x.component.ts / x.component.spec.ts); Playwright specs live in e2e/
- Backend Java code is formatted with Spotless (Google Java Format) and checked with Checkstyle (configured in checkstyle.xml)
- Backend database schema changes rely on Hibernate ddl-auto=update as a placeholder; the comments indicate Flyway migrations should replace this before real data is held
- Backend falls back to an in-memory H2 database when no DATABASE_URL is configured
- The backend's OpenAPI document is the single source of truth the frontend's typed client is generated from (via gen:api)
<!-- sdlc:auto:end conventions -->

<!-- sdlc:auto:start testing -->
| Name | Command | Description |
|---|---|---|
| frontend unit tests | `npm test` | Runs Vitest component tests (Angular TestBed) under src/**/*.spec.ts in jsdom |
| frontend e2e tests | `npm run test:e2e` | Runs Playwright acceptance tests from e2e/; builds/serves the app and boots the backend automatically unless E2E_BASE_URL is set |
| install e2e browser | `npm run test:e2e:install` | Installs the Chromium browser Playwright needs |
| frontend lint | `npm run lint` | Runs ESLint over the whole frontend app (gate used by the platform) |
| frontend format check | `npm run format:check` | Checks formatting with Prettier without writing changes |
| backend tests | `sh mvnw test` | Runs backend JUnit tests (including *IT integration tests) with JaCoCo coverage |
| backend style checks | `sh mvnw checkstyle:check spotless:check` | Verifies Java code style and formatting compliance |
| backend format | `sh mvnw spotless:apply` | Auto-formats backend Java code to pass spotless:check |
<!-- sdlc:auto:end testing -->

<!-- sdlc:auto:start troubleshooting -->
| Problem | Solution |
|---|---|
| Backend fails to connect to PostgreSQL or no DATABASE_URL is set | Either run `docker-compose up -d db` to provide a local PostgreSQL instance, or rely on the backend's automatic fallback to an in-memory H2 database for a quick local run |
| Frontend screens don't reflect real backend data | The frontend currently runs on seeded sample data by design; wiring a screen to a live endpoint (via the generated client in src/api/client.ts) is a separate task, not something already done |
| `npm run gen:api` fails or produces an empty schema | Ensure the backend builds and its OpenApiExport test runs successfully first (it requires the backend's Maven wrapper and dependencies to be resolvable) |
| Playwright e2e run fails to start the backend/frontend servers | Confirm Java 21 and Node are installed and ports 8000 (backend) and 4173 (frontend preview) are free; the suite builds and boots both automatically unless E2E_BASE_URL points at a running deployment |
| Backend Docker image healthcheck fails | The image has no curl/wget; it uses a small Java HealthCheck class (backend/docker/HealthCheck.java) compiled into the image, so test with `docker exec <container> aisdlc-health` rather than curl |
<!-- sdlc:auto:end troubleshooting -->
