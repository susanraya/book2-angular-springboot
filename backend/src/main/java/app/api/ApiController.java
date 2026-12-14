package app.api;

import app.model.Book;
import app.model.BookRepository;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Handlers for API.
 *
 * <p>Endpoints the approved API spec declares without naming a component that owns them.
 */
@RestController
public class ApiController {

  private static final String BEARER_PREFIX = "Bearer ";

  /** Default cap on how many books a single shelf may hold (ARCH-PATH-add-book-limit). */
  private static final int MAX_BOOKS_PER_SHELF = 50;

  private final SessionRepository sessionRepository;
  private final ShelveRepository shelveRepository;
  private final BookRepository bookRepository;

  /**
   * Legacy single-dependency constructor, kept for existing unit tests that build this controller
   * directly with only a {@link SessionRepository}; such a controller cannot serve the shelf or
   * book endpoints that need {@link ShelveRepository} and {@link BookRepository}.
   */
  public ApiController(SessionRepository sessionRepository) {
    this(sessionRepository, null, null);
  }

  @Autowired
  public ApiController(
      SessionRepository sessionRepository,
      ShelveRepository shelveRepository,
      BookRepository bookRepository) {
    this.sessionRepository = sessionRepository;
    this.shelveRepository = shelveRepository;
    this.bookRepository = bookRepository;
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
  public List<Map<String, Object>> getApiShelves() {
    User owner = currentUser();
    List<Shelve> shelves = shelveRepository.findByOwnerOrderByCreatedAtDesc(owner);
    List<Map<String, Object>> response = new ArrayList<>();
    for (Shelve shelf : shelves) {
      response.add(shelfResponse(shelf, bookRepository.countByShelf(shelf)));
    }
    return response;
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
  public Map<String, Object> postApiShelves(
      @RequestBody(required = false) Map<String, String> body) {
    User owner = currentUser();
    String name = body == null ? null : body.get("name");
    validateShelfName(name);
    if (shelveRepository.existsByOwnerAndNameIgnoreCase(owner, name)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A shelf with this name already exists.");
    }
    Shelve shelf = new Shelve();
    shelf.setOwner(owner);
    shelf.setName(name);
    shelf.setCreatedAt(LocalDateTime.now());
    shelf = shelveRepository.save(shelf);
    return shelfResponse(shelf, 0);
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
  public Map<String, Object> patchApiShelvesByShelfid(
      @PathVariable("shelfId") String shelfId,
      @RequestBody(required = false) Map<String, String> body) {
    User owner = currentUser();
    Shelve shelf = findOwnedShelf(shelfId, owner);
    String name = body == null ? null : body.get("name");
    validateShelfName(name);
    if (!name.equalsIgnoreCase(shelf.getName())
        && shelveRepository.existsByOwnerAndNameIgnoreCase(owner, name)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A shelf with this name already exists.");
    }
    shelf.setName(name);
    shelf = shelveRepository.save(shelf);
    return shelfResponse(shelf, bookRepository.countByShelf(shelf));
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
    User owner = currentUser();
    Shelve shelf = findOwnedShelf(shelfId, owner);
    bookRepository.deleteAll(bookRepository.findByShelfOrderByCreatedAtDesc(shelf));
    shelveRepository.delete(shelf);
    return Map.of();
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
  public List<Map<String, Object>> getApiShelvesByShelfidBooks(
      @PathVariable("shelfId") String shelfId) {
    User owner = currentUser();
    Shelve shelf = findOwnedShelf(shelfId, owner);
    List<Map<String, Object>> response = new ArrayList<>();
    for (Book book : bookRepository.findByShelfOrderByCreatedAtDesc(shelf)) {
      response.add(bookResponse(book));
    }
    return response;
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
  public Map<String, Object> postApiShelvesByShelfidBooks(
      @PathVariable("shelfId") String shelfId,
      @RequestBody(required = false) Map<String, String> body) {
    User owner = currentUser();
    Shelve shelf = findOwnedShelf(shelfId, owner);
    String title = body == null ? null : body.get("title");
    String author = body == null ? null : body.get("author");
    if (title == null || title.isBlank() || author == null || author.isBlank()) {
      throw ErrorCode.VALIDATION_ERROR.toException();
    }
    if (bookRepository.countByShelf(shelf) >= MAX_BOOKS_PER_SHELF) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "This shelf is full.");
    }
    Book book = new Book();
    book.setShelf(shelf);
    book.setTitle(title);
    book.setAuthor(author);
    book.setRead(false);
    book.setCreatedAt(LocalDateTime.now());
    book = bookRepository.save(book);
    return bookResponse(book);
  }

  /** Toggle a book between read and not-read. Other users' books report not found. */
  @Operation(
      operationId = "patch_api_books_by_bookid_read",
      summary = "Toggle a book between read and not-read. Other users' books report not found.")
  @PatchMapping("/api/books/{bookId}/read")
  public Map<String, Object> patchApiBooksByBookidRead(@PathVariable("bookId") String bookId) {
    User owner = currentUser();
    Book book = findOwnedBook(bookId, owner);
    book.setRead(!Boolean.TRUE.equals(book.getRead()));
    book = bookRepository.save(book);
    return bookResponse(book);
  }

  /** Delete one of the user's books. Other users' books report not found. */
  @Operation(
      operationId = "delete_api_books_by_bookid",
      summary = "Delete one of the user's books. Other users' books report not found.")
  @DeleteMapping("/api/books/{bookId}")
  public Map<String, String> deleteApiBooksByBookid(@PathVariable("bookId") String bookId) {
    User owner = currentUser();
    Book book = findOwnedBook(bookId, owner);
    bookRepository.delete(book);
    return Map.of();
  }

  private Shelve findOwnedShelf(String shelfId, User owner) {
    Long id = parseId(shelfId);
    return shelveRepository
        .findByIdAndOwner(id, owner)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shelf not found."));
  }

  private Book findOwnedBook(String bookId, User owner) {
    Long id = parseId(bookId);
    return bookRepository
        .findByIdAndOwner(id, owner)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found."));
  }

  private static Long parseId(String raw) {
    try {
      return Long.valueOf(raw);
    } catch (NumberFormatException e) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found.");
    }
  }

  private static void validateShelfName(String name) {
    if (name == null || name.isBlank() || name.length() > 100) {
      throw ErrorCode.VALIDATION_ERROR.toException();
    }
  }

  private static Map<String, Object> shelfResponse(Shelve shelf, long bookCount) {
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("id", String.valueOf(shelf.getId()));
    response.put("name", shelf.getName());
    response.put("bookCount", bookCount);
    return response;
  }

  private static Map<String, Object> bookResponse(Book book) {
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("id", String.valueOf(book.getId()));
    response.put("title", book.getTitle());
    response.put("author", book.getAuthor());
    response.put("read", book.getRead());
    return response;
  }
}
