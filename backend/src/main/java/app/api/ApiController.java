package app.api;

import app.Stubs;
import app.model.Session;
import app.model.SessionRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import app.security.SignOutResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handlers for API.
 *
 * <p>Endpoints the approved API spec declares without naming a component that owns them.
 *
 * <p>Every handler besides sign-out is a stub returning a placeholder. The shape comes from the
 * approved API spec; the behaviour does not exist yet.
 */
@RestController
public class ApiController {

  private static final String BEARER_PREFIX = "Bearer ";

  private final SessionRepository sessionRepository;
  private final ShelveRepository shelveRepository;

  /**
   * Legacy single-dependency constructor, kept for existing unit tests that build this controller
   * directly with only a {@link SessionRepository}; such a controller cannot serve the shelf
   * endpoints that need {@link ShelveRepository}.
   */
  public ApiController(SessionRepository sessionRepository) {
    this(sessionRepository, null);
  }

  @Autowired
  public ApiController(SessionRepository sessionRepository, ShelveRepository shelveRepository) {
    this.sessionRepository = sessionRepository;
    this.shelveRepository = shelveRepository;
  }

  /** The signed-in user the current request was authenticated as. */
  private User currentUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    if (principal instanceof User user) {
      return user;
    }
    throw ErrorCode.SESSION_INVALID.toException();
  }

  /** Revoke the current session token so it can no longer be used. */
  @Operation(
      operationId = "post_api_auth_sign_out",
      summary = "Revoke the current session token so it can no longer be used.")
  @ApiResponse(
      responseCode = "401",
      description =
          "The session token is missing, was already revoked, or has expired from inactivity.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/api/auth/sign-out")
  public SignOutResponse postApiAuthSignOut(HttpServletRequest request) {
    Session session =
        currentLiveSession(request).orElseThrow(ErrorCode.SESSION_INVALID::toException);
    session.setRevoked(true);
    sessionRepository.save(session);
    return new SignOutResponse();
  }

  /**
   * Resolves the bearer token on the request to its session, when that session is neither revoked
   * nor expired from inactivity.
   */
  private Optional<Session> currentLiveSession(HttpServletRequest request) {
    String token = bearerToken(request);
    if (token == null) {
      return Optional.empty();
    }
    return sessionRepository
        .findByToken(token)
        .filter(session -> !Boolean.TRUE.equals(session.getRevoked()))
        .filter(session -> session.getExpiresAt().isAfter(LocalDateTime.now()));
  }

  private static String bearerToken(HttpServletRequest request) {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith(BEARER_PREFIX)) {
      return header.substring(BEARER_PREFIX.length()).trim();
    }
    return null;
  }

  /** Return the signed-in user; used by the SPA to confirm the session is still valid. */
  @Operation(
      operationId = "get_api_me",
      summary = "Return the signed-in user; used by the SPA to confirm the session is still valid.")
  @ApiResponse(
      responseCode = "401",
      description = "The session token is missing, was revoked, or has expired from inactivity.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/api/me")
  public MeResponse getApiMe(HttpServletRequest request) {
    Session session =
        currentLiveSession(request).orElseThrow(ErrorCode.SESSION_INVALID::toException);
    User user = session.getUser();
    return new MeResponse(user.getId(), user.getEmail());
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
  public Map<String, String> postApiShelves(
      @RequestBody(required = false) Map<String, String> body) {
    User owner = currentUser();
    String name = body == null ? null : body.get("name");
    if (name == null || name.isBlank() || name.length() > 100) {
      throw ErrorCode.VALIDATION_ERROR.toException();
    }
    Shelve shelf = new Shelve();
    shelf.setOwner(owner);
    shelf.setName(name);
    shelf.setCreatedAt(LocalDateTime.now());
    shelf = shelveRepository.save(shelf);
    return Map.of("id", String.valueOf(shelf.getId()), "name", shelf.getName());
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
