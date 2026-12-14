# Planning

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
### PLAN-EPIC-001 · approved · source: planning:EPIC-001

Individuals create a personal account with email and password, then sign in and sign out; signed-out visitors see only the sign-in page.

Assumption: the app is a web application backed by PostgreSQL; authentication uses email and password with passwords stored only in securely hashed form; no third-party external services are used. Assumption: the app is free -- there are no payments, plans or billing.

**Related:** US-001, US-002, US-003, US-004, US-005

### PLAN-EPIC-002 · approved · source: planning:EPIC-002

Each signed-in user manages only their own shelves and books in full isolation.

Any attempt to access another user's shelf or book is reported as not found rather than revealing that it exists.

**Related:** US-006

### PLAN-EPIC-003 · approved · source: planning:EPIC-003

Users create, rename, and delete their own shelves, with per-user unique names up to 100 characters.

Deleting a shelf also deletes the books on it. Assumption: there is no limit on the number of shelves a user may create.

**Related:** US-007, US-008, US-009

### PLAN-EPIC-004 · approved · source: planning:EPIC-004

Users add books to their shelves with required title and author, view them newest-first with read status, toggle read/not-read, and delete books.

Each shelf holds at most MAX_BOOKS_PER_SHELF books. Assumption: MAX_BOOKS_PER_SHELF is a global server-side configuration value (default 50) applying to all shelves, not editable per shelf by users. Assumption: the book list is ordered newest-first with no additional pagination. Out of scope for this version: editing a book's title or author after it is added, moving a book between shelves, and book cover image uploads.

**Related:** US-010, US-011, US-012, US-013
<!-- sdlc:auto:end narrative -->
