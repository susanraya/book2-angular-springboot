<!-- sdlc:auto:start adr -->
# ADR-0001: Use Angular 22 for Frontend

Status: Accepted  
Date: 2026-12-14

## Context and Problem Statement

Which Frontend technology does the project use? Decided in architecture v1.

## Considered Options

- Angular 22
- React
- Vue

## Decision Outcome

Chosen option: Angular 22, because Approved stack. The SPA renders the sign-in/sign-up pages and the shelf and book views, stores the opaque session token, and attaches it as Authorization: Bearer on every call. It reads the API base URL from the environment.

## Consequences

Angular's built-in router guards make 'signed-out visitors see only the sign-in page' straightforward; its larger baseline is more than a tiny app strictly needs but keeps structure consistent.
<!-- sdlc:auto:end adr -->