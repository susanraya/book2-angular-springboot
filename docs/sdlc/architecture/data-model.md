# Data Model

<!-- sdlc:auto:start entities -->
### users

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| email | varchar(320) | False | — | False |
| password_hash | varchar(255) | False | — | False |
| created_at | timestamptz | False | — | False |

### sessions

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| token | varchar(255) | False | — | False |
| user_id | bigint | False | users.id | False |
| created_at | timestamptz | False | — | False |
| last_active_at | timestamptz | False | — | False |
| expires_at | timestamptz | False | — | False |
| revoked | boolean | False | — | False |

### shelves

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| owner_id | bigint | False | users.id | False |
| name | varchar(100) | False | — | False |
| created_at | timestamptz | False | — | False |

### books

| Field | Type | PK | FK | Nullable |
|---|---|---|---|---|
| id | bigint | True | — | False |
| shelf_id | bigint | False | shelves.id | False |
| title | varchar(255) | False | — | False |
| author | varchar(255) | False | — | False |
| read | boolean | False | — | False |
| created_at | timestamptz | False | — | False |
<!-- sdlc:auto:end entities -->

<!-- sdlc:auto:start relationships -->
| Source | Target | Type |
|---|---|---|
| users | sessions | one-to-many |
| users | shelves | one-to-many |
| shelves | books | one-to-many |
<!-- sdlc:auto:end relationships -->

<!-- sdlc:auto:start er-diagram -->
```mermaid
erDiagram
  users {
    bigint id PK
    varchar_320_ email
    varchar_255_ password_hash
    timestamptz created_at
  }
  sessions {
    bigint id PK
    varchar_255_ token
    bigint user_id FK
    timestamptz created_at
    timestamptz last_active_at
    timestamptz expires_at
    boolean revoked
  }
  shelves {
    bigint id PK
    bigint owner_id FK
    varchar_100_ name
    timestamptz created_at
  }
  books {
    bigint id PK
    bigint shelf_id FK
    varchar_255_ title
    varchar_255_ author
    boolean read
    timestamptz created_at
  }
  users ||--o{ sessions : "one-to-many"
  users ||--o{ shelves : "one-to-many"
  shelves ||--o{ books : "one-to-many"
```
<!-- sdlc:auto:end er-diagram -->
