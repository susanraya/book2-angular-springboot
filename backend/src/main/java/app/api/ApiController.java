package app.api;

import app.Stubs;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handlers for API.
 *
 * <p>Endpoints the approved API spec declares without naming a component that owns them.
 *
 * <p>Every handler is a stub returning a placeholder. The shape comes from the approved API spec;
 * the behaviour does not exist yet.
 */
@RestController
public class ApiController {

  /**
   * Authenticate and establish a server-side session; returns an opaque token in the body. Invalid
   * credentials return a generic error.
   */
  @Operation(
      operationId = "post_api_auth_sign_in",
      summary =
          "Authenticate and establish a server-side session; returns an opaque token in the body. Invalid credentials return a generic error.")
  @PostMapping("/api/auth/sign-in")
  public Map<String, String> postApiAuthSignIn() {
    return Stubs.notImplemented("POST /api/auth/sign-in");
  }

  /** Revoke the current session token so it can no longer be used. */
  @Operation(
      operationId = "post_api_auth_sign_out",
      summary = "Revoke the current session token so it can no longer be used.")
  @PostMapping("/api/auth/sign-out")
  public Map<String, String> postApiAuthSignOut() {
    return Stubs.notImplemented("POST /api/auth/sign-out");
  }

  /** Return the signed-in user; used by the SPA to confirm the session is still valid. */
  @Operation(
      operationId = "get_api_me",
      summary = "Return the signed-in user; used by the SPA to confirm the session is still valid.")
  @GetMapping("/api/me")
  public Map<String, String> getApiMe() {
    return Stubs.notImplemented("GET /api/me");
  }

  /** List the signed-in user's shelves. */
  @Operation(operationId = "get_api_shelves", summary = "List the signed-in user's shelves.")
  @GetMapping("/api/shelves")
  public Map<String, String> getApiShelves() {
    return Stubs.notImplemented("GET /api/shelves");
  }

  /**
   * Create a shelf with a name up to 100 characters. Rejects empty/too-long names and duplicate
   * names for this user.
   */
  @Operation(
      operationId = "post_api_shelves",
      summary =
          "Create a shelf with a name up to 100 characters. Rejects empty/too-long names and duplicate names for this user.")
  @PostMapping("/api/shelves")
  public Map<String, String> postApiShelves() {
    return Stubs.notImplemented("POST /api/shelves");
  }

  /**
   * Rename one of the user's shelves under the same uniqueness and length rules. Other users'
   * shelves report not found.
   */
  @Operation(
      operationId = "patch_api_shelves_by_shelfid",
      summary =
          "Rename one of the user's shelves under the same uniqueness and length rules. Other users' shelves report not found.")
  @PatchMapping("/api/shelves/{shelfId}")
  public Map<String, String> patchApiShelvesByShelfid(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("PATCH /api/shelves/{shelfId}");
  }

  /**
   * Delete one of the user's shelves, cascading to its books. Other users' shelves report not
   * found.
   */
  @Operation(
      operationId = "delete_api_shelves_by_shelfid",
      summary =
          "Delete one of the user's shelves, cascading to its books. Other users' shelves report not found.")
  @DeleteMapping("/api/shelves/{shelfId}")
  public Map<String, String> deleteApiShelvesByShelfid(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("DELETE /api/shelves/{shelfId}");
  }

  /**
   * List books on one of the user's shelves, newest-first, with title, author and read status.
   * Empty shelf returns an empty list.
   */
  @Operation(
      operationId = "get_api_shelves_by_shelfid_books",
      summary =
          "List books on one of the user's shelves, newest-first, with title, author and read status. Empty shelf returns an empty list.")
  @GetMapping("/api/shelves/{shelfId}/books")
  public Map<String, String> getApiShelvesByShelfidBooks(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("GET /api/shelves/{shelfId}/books");
  }

  /**
   * Add a book with required title and author to one of the user's shelves; starts as not-read.
   * Rejects missing fields and a full shelf.
   */
  @Operation(
      operationId = "post_api_shelves_by_shelfid_books",
      summary =
          "Add a book with required title and author to one of the user's shelves; starts as not-read. Rejects missing fields and a full shelf.")
  @PostMapping("/api/shelves/{shelfId}/books")
  public Map<String, String> postApiShelvesByShelfidBooks(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("POST /api/shelves/{shelfId}/books");
  }

  /** Toggle a book between read and not-read. Other users' books report not found. */
  @Operation(
      operationId = "patch_api_books_by_bookid_read",
      summary = "Toggle a book between read and not-read. Other users' books report not found.")
  @PatchMapping("/api/books/{bookId}/read")
  public Map<String, String> patchApiBooksByBookidRead(@PathVariable("bookId") String bookId) {
    return Stubs.notImplemented("PATCH /api/books/{bookId}/read");
  }

  /** Delete one of the user's books. Other users' books report not found. */
  @Operation(
      operationId = "delete_api_books_by_bookid",
      summary = "Delete one of the user's books. Other users' books report not found.")
  @DeleteMapping("/api/books/{bookId}")
  public Map<String, String> deleteApiBooksByBookid(@PathVariable("bookId") String bookId) {
    return Stubs.notImplemented("DELETE /api/books/{bookId}");
  }
}
