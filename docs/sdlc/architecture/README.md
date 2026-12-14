# Architecture

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
## Overview

### ARCH-COMP-web-spa · approved · source: architecture:web_spa

Angular 22 single-page app is the sole user-facing surface: sign-up, sign-in, sign-out, and shelf/book management.

Component: Angular Web App (Angular 22). Single-page UI for sign-up, sign-in, sign-out, and managing shelves and books. Stores the opaque session token and sends it as Authorization: Bearer on every API call. Shows only the sign-in/sign-up pages when no valid token is present.

**Related:** US-001, US-002, US-003, US-007, US-008

### ARCH-COMP-api · approved · source: architecture:api

Spring Boot 4.1 REST API owns authentication, session management, per-user authorization/isolation, shelf and book CRUD, name-uniqueness, cascade delete, and the shelf-size limit.

Component: Bookshelf REST API (Spring Boot 4.1). Handles authentication (sign-up/sign-in/sign-out), server-side session management, per-user authorization and isolation, shelf and book CRUD, shelf-name uniqueness, cascade delete, and MAX_BOOKS_PER_SHELF enforcement.

**Related:** US-001, US-002, US-003, US-004, US-005, US-006, US-007, US-008, US-009, US-010, US-011, US-012

### ARCH-COMP-db · approved · source: architecture:db

PostgreSQL 16 stores users, sessions, shelves, and books, enforcing per-user unique shelf names and cascading shelf deletion to books at the database level.

Component: PostgreSQL Database (PostgreSQL 16). Relational storage for users, sessions, shelves, and books. Enforces per-user unique shelf names via a unique index and cascades shelf deletion to books via a foreign key.

**Related:** US-004, US-005, US-011, US-012

### ARCH-PATH-signin · approved · source: architecture:critical_path:sign-in-session

Sign-in verifies the password hash, creates and persists an opaque session token, and returns it for the SPA to use as a bearer token on later calls.

User submits email and password. API verifies the hash, creates an opaque session token, persists it, and returns it in the response body. The SPA stores it and sends it as Authorization: Bearer on later calls. Invalid credentials return a generic error that does not reveal which field was wrong.

**Related:** US-002

### ARCH-PATH-authz-isolation · approved · source: architecture:critical_path:authorize-and-isolate

Every protected request is authorized via a filter resolving the bearer token to an active session; any resource not owned by the caller is reported as 404, hiding its existence.

Every protected request carries Authorization: Bearer <token>. A filter resolves the token to an active, non-expired session and loads the user. Any shelf or book that does not belong to that user is reported as 404 not found, hiding its existence.

**Related:** US-011

### ARCH-PATH-add-book-limit · approved · source: architecture:critical_path:add-book-full-shelf

Adding a book validates required fields, confirms ownership, and enforces MAX_BOOKS_PER_SHELF before insert, rejecting a full shelf with a specific message.

User adds a book to a shelf they own. The server validates title and author are non-empty, confirms ownership, and counts existing books against MAX_BOOKS_PER_SHELF before inserting the new book as not-read. A full shelf is rejected with a shelf-full message.

**Related:** US-006, US-012

### ARCH-ENTITIES-data-model · approved · source: architecture:entities

Four entities -- users, sessions, shelves, books -- model accounts, server-side sessions, owned shelves, and the books on them.

users: id, email, password_hash, created_at. sessions: id, token, user_id, created_at, last_active_at, expires_at, revoked. shelves: id, owner_id, name, created_at. books: id, shelf_id, title, author, read, created_at.

**Related:** US-001, US-002, US-003, US-004, US-005, US-006, US-008, US-009, US-010, US-011, US-012

### ARCH-ENDPOINTS-auth · approved · source: architecture:endpoints:auth

Auth endpoints cover sign-up, sign-in, sign-out, and session-check.

POST /api/auth/sign-up - create an account with a valid email and password; rejects a duplicate email or invalid/missing input. POST /api/auth/sign-in - authenticate and establish a server-side session; returns an opaque token in the body; invalid credentials return a generic error. POST /api/auth/sign-out - revoke the current session token so it can no longer be used. GET /api/me - return the signed-in user; used by the SPA to confirm the session is still valid.

**Related:** US-001, US-002, US-003

### ARCH-ENDPOINTS-shelves · approved · source: architecture:endpoints:shelves

Shelf endpoints support listing, creating (with name-length and uniqueness checks), renaming, and deleting (cascading), all scoped to the owner.

GET /api/shelves - list the signed-in user's shelves. POST /api/shelves - create a shelf with a name up to 100 characters; rejects empty/too-long names and duplicate names for this user. PATCH /api/shelves/{shelfId} - rename one of the user's shelves under the same uniqueness and length rules; other users' shelves report not found. DELETE /api/shelves/{shelfId} - delete one of the user's shelves, cascading to its books; other users' shelves report not found.

**Related:** US-004, US-005, US-007, US-011

### ARCH-ENDPOINTS-books · approved · source: architecture:endpoints:books

Book endpoints support listing books newest-first, adding with required fields and shelf-full check, toggling read status, and deleting -- all scoped to the owner.

GET /api/shelves/{shelfId}/books - list books on one of the user's shelves, newest-first, with title, author and read status; empty shelf returns an empty list. POST /api/shelves/{shelfId}/books - add a book with required title and author to one of the user's shelves; starts as not-read; rejects missing fields and a full shelf. PATCH /api/books/{bookId}/read - toggle a book between read and not-read; other users' books report not found. DELETE /api/books/{bookId} - delete one of the user's books; other users' books report not found.

**Related:** US-006, US-008, US-009, US-010, US-011, US-012

### ARCH-DEPLOY-spa · approved · source: architecture:deployment_node:Angular SPA

The Angular SPA build is served as static files from S3 + CloudFront.

Deployment node: Angular SPA - Static site hosting (S3 + CloudFront), serving static files (Angular 22 build).

### ARCH-DEPLOY-api · approved · source: architecture:deployment_node:Bookshelf API

The Spring Boot API runs as a containerised JVM service on ECS Fargate or a small EC2 instance.

Deployment node: Bookshelf API - Containerised Spring Boot app (ECS Fargate / small EC2), running the JVM, Spring Boot 4.1.

### ARCH-DEPLOY-db · approved · source: architecture:deployment_node:PostgreSQL

PostgreSQL is hosted as a managed Amazon RDS instance.

Deployment node: PostgreSQL - Amazon RDS for PostgreSQL, PostgreSQL 16.

### ARCH-TECH-frontend · approved · source: architecture:technology:Frontend

Angular 22 was approved over React and Vue for the SPA.

Frontend: Angular 22 (alternatives considered: React, Vue). Approved stack. The SPA renders the sign-in/sign-up pages and the shelf and book views, stores the opaque session token, and attaches it as Authorization: Bearer on every call. It reads the API base URL from the environment.

**Related:** US-001, US-002, US-003, US-007, US-008

### ARCH-TECH-backend · approved · source: architecture:technology:Backend

Spring Boot 4.1 was approved over Node/Express and FastAPI for the REST backend.

Backend: Spring Boot 4.1 (alternatives considered: Node/Express, FastAPI). Approved stack. Hosts the REST API, a session-auth filter for opaque bearer tokens, per-user authorization, and the MAX_BOOKS_PER_SHELF rule. Uses Spring Data JPA against PostgreSQL.

**Related:** US-001, US-002, US-003, US-004, US-005, US-006, US-009, US-010, US-011, US-012

### ARCH-TECH-database · approved · source: architecture:technology:Database

PostgreSQL 16 was approved over MySQL and SQLite, chosen for its per-user unique-index and cascade-delete support.

Database: PostgreSQL 16 (alternatives considered: MySQL, SQLite). Approved stack. A unique index on (owner_id, lower(name)) gives per-user 'name is taken' directly, and an ON DELETE CASCADE foreign key makes deleting a shelf delete its books automatically.

**Related:** US-004, US-005, US-011

### ARCH-TECH-cloud · approved · source: architecture:technology:Cloud

AWS was approved over Google Cloud and Azure as the single-region hosting platform.

Cloud: AWS (alternatives considered: Google Cloud, Azure). Approved stack. S3 + CloudFront serve the Angular SPA, a container/EC2 runs the Spring Boot API, and RDS provides managed PostgreSQL 16 with encryption at rest, all single-region and usage-billed.
<!-- sdlc:auto:end narrative -->

<!-- sdlc:auto:start building-blocks -->
## Building Block View

| ID | Name | Technology | Responsibility | Depends on |
|---|---|---|---|---|
| web_spa | Angular Web App | Angular 22 | Single-page UI for sign-up, sign-in, sign-out, and managing shelves and books. Stores the opaque session token and sends it as Authorization: Bearer on every API call. Shows only the sign-in/sign-up pages when no valid token is present. | api |
| api | Bookshelf REST API | Spring Boot 4.1 | Spring Boot REST backend: authentication (sign-up/sign-in/sign-out), server-side session management, per-user authorization and isolation, shelf and book CRUD, shelf-name uniqueness, cascade delete, and MAX_BOOKS_PER_SHELF enforcement. | db |
| db | PostgreSQL Database | PostgreSQL 16 | Relational storage for users, sessions, shelves, and books. Enforces per-user unique shelf names via a unique index and cascades shelf deletion to books via a foreign key. | — |

```mermaid
graph TD
  c_web_spa["Angular Web App"]
  c_api["Bookshelf REST API"]
  c_db["PostgreSQL Database"]
  c_web_spa --> c_api
  c_api --> c_db
```
<!-- sdlc:auto:end building-blocks -->

<!-- sdlc:auto:start runtime -->
## Runtime View

### Sign in and establish session

User submits email and password. API verifies the hash, creates an opaque session token, persists it, and returns it in the response body. The SPA stores it and sends it as Authorization: Bearer on later calls. Invalid credentials return a generic error that does not reveal which field was wrong.

- **Components:** web_spa, api, db
- **Modules:** AuthController, AuthService, SessionService, UserRepository, SessionRepository, PasswordHasher
- **Key functions:** signIn(email, password), verifyPassword(raw, hash), createSession(userId), toTokenResponse(session)

```mermaid
sequenceDiagram
  participant U as Angular SPA
  participant A as AuthController
  participant S as AuthService
  participant D as PostgreSQL
  U->>A: POST /api/auth/sign-in email and password
  A->>S: signIn(email, password)
  S->>D: find user by email
  D-->>S: user with password hash
  S->>S: verifyPassword(raw, hash)
  S->>D: insert session row with opaque token
  D-->>S: session persisted
  S-->>A: token and expiry
  A-->>U: 200 token in body
  U->>U: store token for Authorization Bearer
```

### Authorize request and enforce isolation

Every protected request carries Authorization: Bearer <token>. A filter resolves the token to an active, non-expired session and loads the user. Any shelf or book that does not belong to that user is reported as 404 not found, hiding its existence.

- **Components:** web_spa, api, db
- **Modules:** SessionAuthFilter, SessionService, ShelfService, BookService, ShelfRepository, BookRepository
- **Key functions:** resolveSession(token), requireUser(request), getShelfForUser(shelfId, userId), getBookForUser(bookId, userId)

```mermaid
sequenceDiagram
  participant U as Angular SPA
  participant F as SessionAuthFilter
  participant C as ShelfController
  participant D as PostgreSQL
  U->>F: GET /api/shelves/42/books Bearer token
  F->>D: find active session by token
  D-->>F: session and userId or none
  alt no valid session
    F-->>U: 401 sign in again
  else valid
    F->>C: forward with userId
    C->>D: select shelf 42 where owner = userId
    alt not owned
      D-->>C: no row
      C-->>U: 404 not found
    else owned
      D-->>C: shelf and books newest first
      C-->>U: 200 book list
    end
  end
```

### Add a book with full-shelf limit

User adds a book to a shelf they own. The server validates title and author are non-empty, confirms ownership, and counts existing books against MAX_BOOKS_PER_SHELF before inserting the new book as not-read. A full shelf is rejected with a shelf-full message.

- **Components:** web_spa, api, db
- **Modules:** BookController, BookService, ShelfRepository, BookRepository, AppSettings
- **Key functions:** addBook(shelfId, userId, title, author), assertOwned(shelfId, userId), countBooks(shelfId), maxBooksPerShelf()

```mermaid
sequenceDiagram
  participant U as Angular SPA
  participant C as BookController
  participant S as BookService
  participant D as PostgreSQL
  U->>C: POST /api/shelves/42/books title and author
  C->>S: addBook(42, userId, title, author)
  S->>S: validate title and author non-empty
  S->>D: select shelf 42 where owner = userId
  alt not owned
    D-->>S: no row
    S-->>U: 404 not found
  else owned
    S->>D: count books on shelf 42
    D-->>S: current count
    alt count greater or equal to max
      S-->>U: 409 shelf is full
    else room available
      S->>D: insert book read=false
      D-->>S: book created
      S-->>U: 201 book
    end
  end
```
<!-- sdlc:auto:end runtime -->

<!-- sdlc:auto:start deployment-view -->
## Deployment View

| Name | Service | Runtime | Scaling | Environment |
|---|---|---|---|---|
| Angular SPA | Static site hosting (S3 + CloudFront) | Static files (Angular 22 build) | CDN edge caching | dev |
| Bookshelf API | Containerised Spring Boot app (ECS Fargate / small EC2) | JVM, Spring Boot 4.1 | Single small task for dev; horizontal scaling available | dev |
| PostgreSQL | Amazon RDS for PostgreSQL | PostgreSQL 16 | Single small managed instance | dev |

| Source | Target | Protocol |
|---|---|---|
| Angular SPA | Bookshelf API | HTTPS |
| Bookshelf API | PostgreSQL | TLS (PostgreSQL wire protocol) |

```mermaid
graph LR
  n_Angular_SPA["Angular SPA<br/>Static site hosting (S3 + CloudFront)"]
  n_Bookshelf_API["Bookshelf API<br/>Containerised Spring Boot app (ECS Fargate / small EC2)"]
  n_PostgreSQL["PostgreSQL<br/>Amazon RDS for PostgreSQL"]
  n_Angular_SPA -->|"HTTPS"| n_Bookshelf_API
  n_Bookshelf_API -->|"TLS (PostgreSQL wire protocol)"| n_PostgreSQL
```
<!-- sdlc:auto:end deployment-view -->

<!-- sdlc:auto:start decisions -->
## Architecture Decisions

| Layer | Choice | ADR |
|---|---|---|
| Frontend | Angular 22 | [ADR-0001](adr/frontend.md) |
| Backend | Spring Boot 4.1 | [ADR-0002](adr/backend.md) |
| Database | PostgreSQL 16 | [ADR-0003](adr/database.md) |
| Cloud | AWS | [ADR-0004](adr/cloud.md) |
<!-- sdlc:auto:end decisions -->

<!-- sdlc:auto:start links -->
## Related Documents

- [Data Model](data-model.md)
- [API Specification](api/openapi.yaml)
- [Architecture Decision Records](adr/README.md)
<!-- sdlc:auto:end links -->
