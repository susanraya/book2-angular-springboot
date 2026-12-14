# Product Requirements

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start narrative -->
## Summary

### REQ-STACK-001 · approved · source: requirements:stack

Technology stack approved by the product owner; must be designed against exactly as specified.

Backend: Spring Boot 4.1. Cloud: AWS -- chosen because a single-region, small-scale app needs modest, dependable hosting for the web app plus a managed PostgreSQL; AWS covers both (e.g. small managed database plus a container or server) and bills by usage, keeping a free low-traffic personal app inexpensive while allowing growth. Database: PostgreSQL 16 -- fits because the data is cleanly relational (users own shelves, shelves hold books) and the rules rely on database guarantees: a unique index enforces per-user shelf-name uniqueness, and a foreign key with cascade delete makes shelf deletion automatically delete its books. Frontend: Angular 22. Requirements version 1, delivery scope: lightweight.

### REQ-SCOPE-001 · approved · source: requirements:scope

Defines what capabilities are in scope versus explicitly excluded for this version.

In scope: email/password sign-up; sign-in/sign-out; sign-in page as the only view for signed-out visitors; per-user isolation of shelves/books (others' items reported not found); create a shelf (name up to 100 chars); per-user unique shelf-name rule; rename a shelf under the same uniqueness rule; delete a shelf cascading to its books; shelf-full limit enforcing max books per shelf; add a book with required title and author; view a shelf's books newest-first with title, author, read status; toggle read/not-read; delete a book; a global server-side max of 50 books per shelf (not editable per shelf); free to use, no payments/plans/billing. Out of scope: email/notifications, payments, file uploads (e.g. book cover images); editing a book's title/author after it is added; moving a book between shelves.

### REQ-FEAT-001 · approved · source: requirements:Sign-in & accounts

Covers account creation, sign-in, sign-out, and the restricted view shown to signed-out visitors.

Sign up with email and password: a signed-out visitor creates an account with a valid email and password; rejected if the email is already registered, or if email/password is missing or the email format is invalid. Sign in: a registered user signs in with email and password to reach their own shelves/books; mismatched details mean the user is not signed in and is told the credentials are invalid. Sign out: ends the session and returns the user to the sign-in page; after signing out, shelf/book pages cannot be opened without signing in again. Sign-in page for visitors: signed-out visitors see only sign-in and sign-up pages; any other requested view shows no shelf/book data and directs them to sign-in.

### REQ-FEAT-002 · approved · source: requirements:My shelves

Covers creating, renaming, deleting shelves, and ensuring users only see their own library.

Create a shelf: name up to 100 characters, belongs to the creator; not created if the name is empty, over 100 characters, or already used by one of the user's shelves (app reports the problem). Rename a shelf: new name must be up to 100 characters and not match another of the user's shelves, otherwise name is unchanged and app reports it's invalid or taken. Delete a shelf and its books: deleting a shelf also deletes all books on it; shelf and books no longer appear. See only my own library: a user views/acts on only their own shelves and books; requesting or changing another user's shelf or book is reported as not found.

### REQ-FEAT-003 · approved · source: requirements:Books on a shelf

Covers adding, viewing, toggling read status, and deleting books on a shelf.

Add a book to a shelf: requires a non-empty title and author; book starts as not-read; not added if title or author is missing, or if the shelf already holds the maximum of 50 books (app reports shelf is full). View books newest-first: books on a shelf listed newest first, each showing title, author, read/not-read status; an empty shelf shows an empty list with no error. Mark a book read or not-read: toggle between read and not-read to track reading progress. Delete a book: removes it from the shelf so it no longer appears; deleting a book frees space on a full shelf so a new book can then be added.

### REQ-NFR-001 · approved · source: requirements:NFR-001

Passwords must be stored only as secure hashes, never in readable form.

[security] Account passwords must never be stored in readable form; kept only as securely hashed values, so a person reading the stored data cannot recover anyone's password.

### REQ-NFR-002 · approved · source: requirements:NFR-002

Sessions must expire after inactivity and end immediately on sign-out.

[security] A signed-in session must stop working after it has been inactive beyond its configured lifetime; signing out must immediately end that session so it can no longer reach the user's shelves and books.

### REQ-NFR-003 · approved · source: requirements:NFR-003

All library views require authentication; unauthenticated requests redirect to sign-in.

[security] A visitor who is not signed in must not be shown any shelf or book data; any request for a view other than sign-in or sign-up directs them to the sign-in page.

### REQ-NFR-004 · approved · source: requirements:NFR-004

Sign-in failures report only a generic invalid-credentials message.

[security] When sign-in details do not match a registered account, the app reports only that the credentials are invalid, without indicating whether the email or the password was wrong.

### REQ-NFR-005 · approved · source: requirements:NFR-005

Each user's shelves and books are private; others' items are reported as not found.

[privacy] A user can see and change only their own shelves and books; any shelf or book belonging to another user is reported as not found, so its contents and even its existence are never revealed.
<!-- sdlc:auto:end narrative -->

<!-- sdlc:auto:start summary -->
**Requirements version:** v1  
**Delivery scope:** lightweight  
**Approved:** 2026-12-14

**Capabilities in scope:** Email and password sign-up, Sign-in and sign-out, Sign-in page as the only view for signed-out visitors, Per-user isolation of shelves and books (others' items reported as not found), Create a shelf with a name up to 100 characters, Per-user unique shelf-name rule (reports when a name is taken), Rename a shelf under the same uniqueness rule, Delete a shelf, cascading to delete its books, Shelf-full limit enforcing the maximum books per shelf, Add a book to a shelf with required title and author, View a shelf's books newest-first showing title, author and read status, Toggle a book between read and not-read, Delete a book, Global server-side maximum of 50 books per shelf (not editable per shelf), Free to use — no payments, plans or billing

**Approved technology stack:**

| Layer | Choice | Rationale |
|---|---|---|
| backend | Spring Boot | — |
| cloud | AWS | A single-region, small-scale app like this needs modest, dependable hosting for the web app and a managed PostgreSQL. AWS covers both (for example a small managed database plus a container or server) and bills by usage, so a free, low-traffic personal app stays inexpensive while leaving room to grow if more readers join. |
| database | PostgreSQL | You specified PostgreSQL, and it fits: your data is cleanly relational (users own shelves, shelves hold books) and your rules depend on guarantees it enforces directly — a unique index gives you 'the name is taken' per user, and a foreign key with cascade delete makes 'deleting a shelf deletes its books' automatic and reliable. |
| frontend | Angular | — |
<!-- sdlc:auto:end summary -->

<!-- sdlc:auto:start epics -->
## EPIC-001: Account Access and Authentication

Individuals create a personal account with email and password, then sign in and sign out. Signed-out visitors see only the sign-in page. Assumption: the app is a web application backed by PostgreSQL; authentication uses email and password with passwords stored only in securely hashed form; no third-party external services are used. Assumption: the app is free — there are no payments, plans or billing.

### US-001: Sign up with email and password

**Priority:** critical

> As a new visitor, I want to create an account with my email and a password, so that I can start managing my own shelves and books.

| ID | Given | When | Then |
|---|---|---|---|
| AC-001 | I am a signed-out visitor on the sign-up form | I submit a valid email address and a password that is not already registered to another account | my account is created, my password is stored only in securely hashed form, and I am able to sign in |
| AC-002 | I am on the sign-up form | I submit an email address that is already registered | the account is not created and the app tells me the email is already in use |
| AC-003 | I am on the sign-up form | I submit with the email or password missing or the email not a valid email format | the account is not created and the app reports the invalid input |

### US-002: Sign in

**Priority:** critical

> As a registered user, I want to sign in with my email and password, so that I can access my shelves and books.

| ID | Given | When | Then |
|---|---|---|---|
| AC-004 | I have a registered account and am signed out | I submit my correct email and password | I am signed in and a session is established that grants me access to my own shelves and books |
| AC-005 | I am on the sign-in page | I submit an email and password that do not match a registered account | I am not signed in and the app reports that the credentials are invalid without revealing which field was wrong |

### US-003: Sign out

**Priority:** high

> As a signed-in user, I want to sign out, so that my session is ended and my account is no longer accessible from this browser.

| ID | Given | When | Then |
|---|---|---|---|
| AC-006 | I am signed in | I sign out | my session is ended and I am returned to the sign-in page |
| AC-007 | I have signed out | I try to open a shelf or book page without signing in again | I am not granted access and I see the sign-in page |

### US-004: Signed-out visitors see only the sign-in page

**Priority:** critical

> As a signed-out visitor, I want to be shown only the sign-in page, so that no shelves or books are accessible without authentication.

| ID | Given | When | Then |
|---|---|---|---|
| AC-008 | I am not signed in | I request any application view other than sign-in or sign-up | I am not shown any shelf or book data and I am directed to the sign-in page |

### US-005: Sessions expire and end when the account is no longer active

**Priority:** medium

> As a user concerned about security, I want my sessions to expire and to end when I sign out, so that access cannot continue indefinitely from a left-open browser.

| ID | Given | When | Then |
|---|---|---|---|
| AC-009 | I have an active signed-in session | the session has been inactive beyond its configured lifetime | the session is no longer valid and I must sign in again to access my shelves and books |
| AC-010 | I am signed in on a browser | I sign out | that session is ended and can no longer be used to access my data |

## EPIC-002: Per-User Data Isolation

Each signed-in user manages only their own shelves and books in full isolation. Any attempt to access another user's shelf or book is reported as not found rather than revealing that it exists.

### US-006: See only my own shelves and books

**Priority:** critical

> As a signed-in user, I want to see and act on only the shelves and books I own, so that my library is private to me.

| ID | Given | When | Then |
|---|---|---|---|
| AC-011 | I am signed in and other users have their own shelves and books | I view my shelves and their books | only shelves and books belonging to me are shown |
| AC-012 | I am signed in | I request a shelf or book that belongs to another user | the app reports it as not found and does not reveal its contents or existence |
| AC-013 | I am signed in | I attempt to rename, delete, or otherwise modify a shelf or book that belongs to another user | the action is rejected and the shelf or book is reported as not found |

## EPIC-003: Shelf Management

Users create, rename, and delete their own shelves. A shelf name is up to 100 characters and must be unique per user; deleting a shelf also deletes the books on it. Assumption: there is no limit on the number of shelves a user may create.

### US-007: Create a shelf

**Priority:** critical

> As a signed-in user, I want to create a shelf with a name, so that I can organise my books.

| ID | Given | When | Then |
|---|---|---|---|
| AC-014 | I am signed in and have no shelf named "To Read" | I create a shelf with the name "To Read" (100 characters or fewer) | the shelf is created and belongs to me |
| AC-015 | I already have a shelf named "To Read" | I try to create another shelf named "To Read" | the shelf is not created and the app reports that the name is taken |
| AC-016 | I am creating a shelf | I submit a name that is empty or longer than 100 characters | the shelf is not created and the app reports the name is invalid |

### US-008: Rename a shelf

**Priority:** high

> As a signed-in user, I want to rename one of my shelves, so that I can correct or update its name.

| ID | Given | When | Then |
|---|---|---|---|
| AC-017 | I own a shelf and have no other shelf named "Favourites" | I rename the shelf to "Favourites" (100 characters or fewer) | the shelf name is updated |
| AC-018 | I own a shelf and already have another shelf named "Favourites" | I try to rename the shelf to "Favourites" | the name is not changed and the app reports that the name is taken |
| AC-019 | I own a shelf | I try to rename it to an empty name or a name longer than 100 characters | the name is not changed and the app reports the name is invalid |

### US-009: Delete a shelf and its books

**Priority:** high

> As a signed-in user, I want to delete one of my shelves, so that I can remove shelves I no longer need.

| ID | Given | When | Then |
|---|---|---|---|
| AC-020 | I own a shelf that contains books | I delete the shelf | the shelf and all books on it are deleted |
| AC-021 | I have deleted a shelf | I view my shelves | the deleted shelf and its books no longer appear |

## EPIC-004: Book Management

Users add books to their shelves with a required title and author, view a shelf's books newest-first with read status, toggle read/not-read, and delete books. Each shelf holds at most MAX_BOOKS_PER_SHELF books. Assumption: MAX_BOOKS_PER_SHELF is a global server-side configuration value (default 50) that applies to all shelves and is not editable per shelf by users. Assumption: the book list is ordered newest-first with no additional pagination. Out of scope for this version: editing a book's title or author after it is added, moving a book between shelves, and book cover image uploads.

### US-010: Add a book to a shelf

**Priority:** critical

> As a signed-in user, I want to add a book with a title and author to one of my shelves, so that I can track the books on that shelf.

| ID | Given | When | Then |
|---|---|---|---|
| AC-022 | I own a shelf that is not full | I add a book with a non-empty title and non-empty author | the book is added to that shelf as not-read |
| AC-023 | I am adding a book | the title or the author is missing | the book is not added and the app reports that title and author are required |
| AC-024 | I own a shelf that already holds MAX_BOOKS_PER_SHELF books (default 50) | I try to add another book to it | the book is not added and the app reports that the shelf is full |

### US-011: View a shelf's books newest-first

**Priority:** high

> As a signed-in user, I want to view the books on one of my shelves, newest first, with their read status, so that I can see what is on the shelf.

| ID | Given | When | Then |
|---|---|---|---|
| AC-025 | I own a shelf with several books added at different times | I view the shelf's books | the books are listed newest-first, each showing its title, author and whether it is read or not-read |
| AC-026 | I own a shelf with no books | I view the shelf's books | an empty list is shown with no error |

### US-012: Toggle a book between read and not-read

**Priority:** medium

> As a signed-in user, I want to mark one of my books as read or back to not-read, so that I can track my reading progress.

| ID | Given | When | Then |
|---|---|---|---|
| AC-027 | I own a book currently marked not-read | I toggle its read status | the book is marked as read |
| AC-028 | I own a book currently marked read | I toggle its read status | the book is marked as not-read |

### US-013: Delete a book

**Priority:** medium

> As a signed-in user, I want to delete one of my books, so that I can remove books I no longer want on the shelf.

| ID | Given | When | Then |
|---|---|---|---|
| AC-029 | I own a book on one of my shelves | I delete the book | the book is removed from the shelf and no longer appears when I view the shelf |
| AC-030 | I have deleted a book, freeing space on a full shelf | I add a new book to that shelf | the book is added because the shelf is now below MAX_BOOKS_PER_SHELF |
<!-- sdlc:auto:end epics -->
