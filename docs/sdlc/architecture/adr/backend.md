<!-- sdlc:auto:start adr -->
# ADR-0002: Use Spring Boot 4.1 for Backend

Status: Accepted  
Date: 2026-12-14

## Context and Problem Statement

Which Backend technology does the project use? Decided in architecture v1.

## Considered Options

- Spring Boot 4.1
- Node/Express
- FastAPI

## Decision Outcome

Chosen option: Spring Boot 4.1, because Approved stack. Hosts the REST API, a session-auth filter for opaque bearer tokens, per-user authorization, and the MAX_BOOKS_PER_SHELF rule. Uses Spring Data JPA against PostgreSQL.

## Consequences

Mature validation and security tooling; JVM memory footprint is heavier than needed for low traffic but fits a small Fargate task or EC2.
<!-- sdlc:auto:end adr -->