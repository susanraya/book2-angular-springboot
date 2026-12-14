# API Reference

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start endpoints -->
| Method | Path | Handler | Source | Summary |
|---|---|---|---|---|
| POST | /api/auth/sign-in | postApiAuthSignIn | `backend/src/main/java/app/security/AuthController.java:38` | Authenticate and establish a server-side session; returns an opaque token in the body. Invalid |
| POST | /api/auth/sign-out | postApiAuthSignOut | `backend/src/main/java/app/api/ApiController.java:86` | Revoke the current session token so it can no longer be used. |
| POST | /api/auth/sign-up | postApiAuthSignUp | `backend/src/main/java/app/auth/AuthController.java:40` | Create an account with a valid email and password. Rejects a duplicate email or invalid/missing |
| DELETE | /api/books/{bookId} | deleteApiBooksByBookid | `backend/src/main/java/app/books/BookController.java:67` | Delete one of the user's books. Other users' books report not found. |
| PATCH | /api/books/{bookId}/read | patchApiBooksByBookidRead | `backend/src/main/java/app/books/BookController.java:53` | Toggle a book between read and not-read. Other users' books report not found. |
| GET | /api/me | getApiMe | `backend/src/main/java/app/api/ApiController.java:126` | Return the signed-in user; used by the SPA to confirm the session is still valid. |
| GET | /api/shelves | getApiShelves | `backend/src/main/java/app/shelves/ShelveController.java:28` | List the signed-in user's shelves. |
| POST | /api/shelves | postApiShelves | `backend/src/main/java/app/shelves/ShelveController.java:51` | Create a shelf with a name up to 100 characters. Rejects empty/too-long names and duplicate |
| DELETE | /api/shelves/{shelfId} | deleteApiShelvesByShelfid | `backend/src/main/java/app/api/ApiController.java:184` | Delete one of the user's shelves, cascading to its books. Other users' shelves report not |
| PATCH | /api/shelves/{shelfId} | patchApiShelvesByShelfid | `backend/src/main/java/app/api/ApiController.java:154` | Rename one of the user's shelves under the same uniqueness and length rules. Other users' |
| GET | /api/shelves/{shelfId}/books | getApiShelvesByShelfidBooks | `backend/src/main/java/app/books/BookController.java:39` | List books on one of the user's shelves, newest-first, with title, author and read status. |
| POST | /api/shelves/{shelfId}/books | postApiShelvesByShelfidBooks | `backend/src/main/java/app/shelves/ShelfBooksController.java:46` | Add a book with required title and author to one of the user's shelves; starts as not-read. |
| GET | /health | health | `backend/src/main/java/app/HealthController.java:11` | — |
<!-- sdlc:auto:end endpoints -->

<!-- sdlc:auto:start drift -->
_Code matches the designed API._
<!-- sdlc:auto:end drift -->

<!-- sdlc:auto:start source -->
Generated from commit `969267a`
<!-- sdlc:auto:end source -->
