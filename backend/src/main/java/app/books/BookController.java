package app.books;

import app.api.ApiError;
import app.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Handlers for reading the books on one of the signed-in user's shelves. */
@RestController
public class BookController {

  private final BookService bookService;

  public BookController(BookService bookService) {
    this.bookService = bookService;
  }

  /**
   * List books on one of the user's shelves, newest-first, with title, author and read status.
   * Empty shelf returns an empty list.
   */
  @Operation(
      operationId = "get_api_shelves_by_shelfid_books",
      summary =
          "List books on one of the user's shelves, newest-first, with title, author and read"
              + " status. Empty shelf returns an empty list.")
  @ApiResponse(
      responseCode = "404",
      description = "The shelf does not exist, or belongs to another user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/api/shelves/{shelfId}/books")
  public List<BookResponse> getApiShelvesByShelfidBooks(@PathVariable("shelfId") String shelfId) {
    User owner = bookService.currentUser();
    return bookService.listBooks(owner, shelfId);
  }

  /** Toggle a book between read and not-read. Other users' books report not found. */
  @Operation(
      operationId = "patch_api_books_by_bookid_read",
      summary = "Toggle a book between read and not-read. Other users' books report not found.")
  @ApiResponse(
      responseCode = "404",
      description = "The book does not exist, or belongs to another user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PatchMapping("/api/books/{bookId}/read")
  public BookResponse patchApiBooksByBookidRead(@PathVariable("bookId") String bookId) {
    User owner = bookService.currentUser();
    return bookService.toggleRead(owner, bookId);
  }

  /** Delete one of the user's books. Other users' books report not found. */
  @Operation(
      operationId = "delete_api_books_by_bookid",
      summary = "Delete one of the user's books. Other users' books report not found.")
  @ApiResponse(
      responseCode = "404",
      description = "The book does not exist, or belongs to another user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @DeleteMapping("/api/books/{bookId}")
  public DeleteBookResponse deleteApiBooksByBookid(@PathVariable("bookId") String bookId) {
    User owner = bookService.currentUser();
    return bookService.deleteBook(owner, bookId);
  }
}
