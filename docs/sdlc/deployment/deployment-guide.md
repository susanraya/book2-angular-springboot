# Deployment Guide

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start how-it-deploys -->
Pushes to `main` run `.github/workflows/deploy.yml`, which builds the API image (if there is a backend) and deploys the SPA to AWS Amplify. Commits touching only `docs/sdlc/**` don't deploy. Deployments can also be started from the platform's Deployment tab.
<!-- sdlc:auto:end how-it-deploys -->

<!-- sdlc:auto:start environments -->
| Name | Service | Runtime | Scaling | Environment |
|---|---|---|---|---|
| Angular SPA | Static site hosting (S3 + CloudFront) | Static files (Angular 22 build) | CDN edge caching | dev |
| Bookshelf API | Containerised Spring Boot app (ECS Fargate / small EC2) | JVM, Spring Boot 4.1 | Single small task for dev; horizontal scaling available | dev |
| PostgreSQL | Amazon RDS for PostgreSQL | PostgreSQL 16 | Single small managed instance | dev |
<!-- sdlc:auto:end environments -->

<!-- sdlc:auto:start live -->
**Frontend URL:** https://p65c71eee8619.dshared.amplifyapp.local

**Backend URL:** https://65c71eee8619.local.awsapprunner.local

**Database:** PostgreSQL · aisdlc_65c71eee8619

**Version:** 969267a5f825

**Commit:** `969267a`

**Finished:** 2026-12-14
<!-- sdlc:auto:end live -->

<!-- sdlc:auto:start topology -->
```mermaid
graph LR
  n_Angular_SPA["Angular SPA<br/>Static site hosting (S3 + CloudFront)"]
  n_Bookshelf_API["Bookshelf API<br/>Containerised Spring Boot app (ECS Fargate / small EC2)"]
  n_PostgreSQL["PostgreSQL<br/>Amazon RDS for PostgreSQL"]
  n_Angular_SPA -->|"HTTPS"| n_Bookshelf_API
  n_Bookshelf_API -->|"TLS (PostgreSQL wire protocol)"| n_PostgreSQL
```
<!-- sdlc:auto:end topology -->
