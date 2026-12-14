# Sprint Plan

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start sprints -->
## Sprint 1: Sprint 1

Users can sign up, sign in, sign out, sessions expire, and non-authenticated visitors only ever see the sign-in page; per-user data isolation is enforced at the API layer.

Capacity: 20 points · Committed: 20

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-001 | Story | Sign up with email and password | 5 | backend-agent | — |
| US-002 | Story | Sign in | 5 | backend-agent | US-001 |
| US-003 | Story | Sign out | 2 | backend-agent | US-002 |
| US-004 | Story | Signed-out visitors see only the sign-in page | 3 | frontend-agent | US-002, US-003 |
| US-006 | Story | See only my own shelves and books | 5 | backend-agent | US-002 |

## Sprint 2: Sprint 2

Users can create, rename and delete shelves (with cascade), add books with the 50-book cap, view a shelf's books newest-first, and toggle read status.

Capacity: 20 points · Committed: 20

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-005 | Story | Sessions expire and end when the account is no longer active | 3 | backend-agent | US-002, US-003 |
| US-007 | Story | Create a shelf | 3 | backend-agent | US-006 |
| US-008 | Story | Rename a shelf | 3 | backend-agent | US-007 |
| US-009 | Story | Delete a shelf and its books | 3 | backend-agent | US-007 |
| US-010 | Story | Add a book to a shelf | 3 | backend-agent | US-006, US-007 |
| US-011 | Story | View a shelf's books newest-first | 3 | frontend-agent | US-010 |
| US-012 | Story | Toggle a book between read and not-read | 2 | backend-agent | US-010 |

## Sprint 3: Sprint 3

Users can delete books, freeing shelf capacity.

Capacity: 20 points · Committed: 2

| Key | Type | Title | Points | Role | Depends on |
|---|---|---|---|---|---|
| US-013 | Story | Delete a book | 2 | backend-agent | US-010 |

## Unscheduled

_Nothing unscheduled._
<!-- sdlc:auto:end sprints -->
