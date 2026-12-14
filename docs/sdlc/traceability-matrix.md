# Traceability Matrix

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start legend -->
Built from recorded links, not written by a model: requirement key → plan item (`source_stable_key`) → development ticket (`stable_key`) → the ticket's test steps → the last live deployment that started after the work finished. **AC tests** counts the story's acceptance criteria that have a test case, and those whose test cases all passed in the latest finished E2E run. **Tests** counts the tests written for the story, and **Result** how many last passed, how many failed and when, as of this page's generation; the Documentation tab shows them live.
<!-- sdlc:auto:end legend -->

<!-- sdlc:auto:start matrix -->
| Requirement | Epic | Title | Plan items | Sprint | Design | Code | Commits | Ticket | Test step | Tests | Result | AC tests | Deployed |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| US-001 | EPIC-001 | Sign up with email and password | US-001 | 1 | POST /api/auth/sign-up, api, db, users, web_spa | backend/src/main/java/app/api/ApiController.java, backend/src/main/java/app/api/ApiError.java, backend/src/main/java/app/api/ErrorCode.java, backend/src/main/java/app/auth/AuthController.java, backend/src/main/java/app/auth/AuthService.java +19 more | c470f00 | delivered | succeeded | 0 | No tests | 0/3 tested · 0/3 passing | 15d569334537 |
| US-002 | EPIC-001 | Sign in | US-002 | 1 | POST /api/auth/sign-in, api, db, sessions, users, web_spa | .env.example, README.md, backend/src/main/java/app/api/ApiController.java, backend/src/main/java/app/api/ApiException.java, backend/src/main/java/app/api/ApiExceptionHandler.java +16 more | 3f8aaea | delivered | succeeded | 0 | No tests | 0/2 tested · 0/2 passing | 15d569334537 |
| US-003 | EPIC-001 | Sign out | US-003 | 1 | POST /api/auth/sign-out, api, db, sessions | backend/src/main/java/app/api/ApiController.java, backend/src/main/java/app/api/ErrorCode.java, backend/src/main/java/app/security/SignOutResponse.java, backend/src/test/java/app/ApiControllerTest.java, backend/src/test/java/app/integration/Us003SignOutIT.java +7 more | 2f73821 | delivered | succeeded | 0 | No tests | 0/2 tested · 0/2 passing | 15d569334537 |
| US-004 | EPIC-001 | Signed-out visitors see only the sign-in page | US-004 | 1 | GET /api/me, api, sessions, web_spa | backend/src/main/java/app/api/ApiController.java, backend/src/main/java/app/api/MeResponse.java, backend/src/main/java/app/security/ApiAuthenticationEntryPoint.java, backend/src/main/java/app/security/SecurityConfig.java, backend/src/test/java/app/api/ApiControllerTest.java +5 more | ce97997 | delivered | succeeded | 0 | No tests | 0/1 tested · 0/1 passing | 15d569334537 |
| US-005 | EPIC-001 | Sessions expire and end when the account is no longer active | US-005 | 2 | api, db, sessions | — | — | not started | not run | 0 | No tests | 0/2 tested · 0/2 passing | — |
| US-006 | EPIC-002 | See only my own shelves and books | US-006 | 1 | api, books, db, shelves, users | backend/src/test/java/app/integration/Us006PrivateLibraryIT.java, frontend/src/screens/shelf-detail.component.spec.ts, frontend/src/screens/shelf-detail.component.ts, frontend/src/screens/shelves.component.spec.ts, frontend/src/screens/shelves.component.ts | f8558c4 | delivered | succeeded | 0 | No tests | 0/3 tested · 0/3 passing | 15d569334537 |
| US-007 | EPIC-003 | Create a shelf | US-007 | 2 | GET /api/shelves, POST /api/shelves, api, db, shelves, web_spa | — | — | not started | not run | 0 | No tests | 0/3 tested · 0/3 passing | — |
| US-008 | EPIC-003 | Rename a shelf | US-008 | 2 | PATCH /api/shelves/{shelfId}, api, db, shelves, web_spa | — | — | not started | not run | 0 | No tests | 0/3 tested · 0/3 passing | — |
| US-009 | EPIC-003 | Delete a shelf and its books | US-009 | 2 | DELETE /api/shelves/{shelfId}, api, books, db, shelves, web_spa | — | — | not started | not run | 0 | No tests | 0/2 tested · 0/2 passing | — |
| US-010 | EPIC-004 | Add a book to a shelf | US-010 | 2 | POST /api/shelves/{shelfId}/books, api, books, db, web_spa | — | — | not started | not run | 0 | No tests | 0/3 tested · 0/3 passing | — |
| US-011 | EPIC-004 | View a shelf's books newest-first | US-011 | 2 | GET /api/shelves/{shelfId}/books, api, books, web_spa | — | — | not started | not run | 0 | No tests | 0/2 tested · 0/2 passing | — |
| US-012 | EPIC-004 | Toggle a book between read and not-read | US-012 | 2 | PATCH /api/books/{bookId}/read, api, books, db, web_spa | — | — | not started | not run | 0 | No tests | 0/2 tested · 0/2 passing | — |
| US-013 | EPIC-004 | Delete a book | US-013 | 3 | DELETE /api/books/{bookId}, api, books, db, web_spa | — | — | not started | not run | 0 | No tests | 0/2 tested · 0/2 passing | — |
<!-- sdlc:auto:end matrix -->
