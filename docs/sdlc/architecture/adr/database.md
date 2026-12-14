<!-- sdlc:auto:start adr -->
# ADR-0003: Use PostgreSQL 16 for Database

Status: Accepted  
Date: 2026-12-14

## Context and Problem Statement

Which Database technology does the project use? Decided in architecture v1.

## Considered Options

- PostgreSQL 16
- MySQL
- SQLite

## Decision Outcome

Chosen option: PostgreSQL 16, because Approved stack. A unique index on (owner_id, lower(name)) gives per-user 'name is taken' directly, and an ON DELETE CASCADE foreign key makes deleting a shelf delete its books automatically.

## Consequences

Relational guarantees match the rules exactly; a single instance is a scaling bottleneck but ample for a personal app.
<!-- sdlc:auto:end adr -->