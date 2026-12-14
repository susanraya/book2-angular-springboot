# Planning

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
### EPIC-001 · approved · source: planning:EPIC-001

Individuals create a personal account with email and password, then sign in and sign out; signed-out visitors see only the sign-in page.

Covers sign-up, sign-in, sign-out, sessions-expire, and signed-out-visitors-see-only-sign-in stories. Stated assumptions: the app is a web application backed by PostgreSQL; authentication is email/password with passwords stored only in securely hashed form; no third-party external services are used; the app is free with no payments, plans or billing.

**Related:** US-001, US-002, US-003, US-004, US-005

### EPIC-002 · approved · source: planning:EPIC-002

Each signed-in user manages only their own shelves and books in full isolation; any attempt to access another user's shelf or book is reported as not found rather than revealing its existence.

Single-story epic enforcing per-user data isolation across all shelf/book views and mutations.

**Related:** US-006

### EPIC-003 · approved · source: planning:EPIC-003

Users create, rename, and delete their own shelves. A shelf name is at most 100 characters and must be unique per user; deleting a shelf also deletes its books.

Covers create-shelf, rename-shelf, and delete-shelf-with-cascade stories. Stated assumption: there is no limit on the number of shelves a user may create.

**Related:** US-007, US-008, US-009

### EPIC-004 · approved · source: planning:EPIC-004

Users add books (required title and author) to their shelves, view a shelf's books newest-first with read status, toggle read/not-read, and delete books; each shelf is capped at MAX_BOOKS_PER_SHELF (default 50).

Covers add-book, view-shelf-books-newest-first, toggle-read-status, and delete-book stories. Stated assumptions: MAX_BOOKS_PER_SHELF is a global server-side configuration value (default 50), not editable per shelf by users; the book list is newest-first with no additional pagination. Out of scope for this version: editing a book's title/author after creation, moving a book between shelves, and book cover image uploads.

**Related:** US-010, US-011, US-012, US-013

### SPRINT-1 · approved · source: plan:Sprint 1

Sprint 1 goal: users can sign up, sign in, sign out; sessions expire; non-authenticated visitors only ever see the sign-in page; per-user data isolation is enforced at the API layer.

Capacity: 20 points. Story-to-sprint linkage is inferred from the sprint goal text (no explicit per-sprint item mapping was given in the input): US-001 Sign up (5 pts, backend-agent), US-002 Sign in (5 pts, backend-agent), US-003 Sign out (2 pts, backend-agent), US-004 Signed-out visitors see only sign-in page (3 pts, frontend-agent), US-005 Sessions expire (3 pts, backend-agent) — sum 18 pts; US-006 See only my own shelves and books (5 pts, backend-agent) is also named by the goal's 'per-user data isolation' clause, though including it would put the sprint at 23 pts against a 20-pt capacity — this discrepancy is noted for human confirmation rather than resolved here.

**Related:** EPIC-001, EPIC-002, US-001, US-002, US-003, US-004, US-005, US-006

### SPRINT-2 · approved · source: plan:Sprint 2

Sprint 2 goal: users can create, rename and delete shelves (with cascade), add books with the 50-book cap, view a shelf's books newest-first, and toggle read status.

Capacity: 20 points. Story-to-sprint linkage inferred from goal text (no explicit mapping given): US-007 Create a shelf (3 pts, backend-agent), US-008 Rename a shelf (3 pts, backend-agent), US-009 Delete a shelf and its books (3 pts, backend-agent), US-010 Add a book to a shelf (3 pts, backend-agent), US-011 View a shelf's books newest-first (3 pts, frontend-agent), US-012 Toggle read status (2 pts, backend-agent) — sum 17 pts, within the 20-pt capacity.

**Related:** EPIC-003, EPIC-004, US-007, US-008, US-009, US-010, US-011, US-012

### SPRINT-3 · approved · source: plan:Sprint 3

Sprint 3 goal: users can delete books, freeing shelf capacity.

Capacity: 20 points. Story-to-sprint linkage inferred from goal text (no explicit mapping given): US-013 Delete a book (2 pts, backend-agent) — sum 2 pts, well under the 20-pt capacity.

**Related:** US-013
<!-- sdlc:auto:end narrative -->
