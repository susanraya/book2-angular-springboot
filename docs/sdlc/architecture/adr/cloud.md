<!-- sdlc:auto:start adr -->
# ADR-0004: Use AWS for Cloud

Status: Accepted  
Date: 2026-12-14

## Context and Problem Statement

Which Cloud technology does the project use? Decided in architecture v1.

## Considered Options

- AWS
- Google Cloud
- Azure

## Decision Outcome

Chosen option: AWS, because Approved stack. S3 + CloudFront serve the Angular SPA, a container/EC2 runs the Spring Boot API, and RDS provides managed PostgreSQL 16 with encryption at rest, all single-region and usage-billed.

## Consequences

Keeps a low-traffic app inexpensive with room to grow; managing separate SPA and API origins requires CORS configuration.
<!-- sdlc:auto:end adr -->