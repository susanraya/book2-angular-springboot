package app.shelves;

import app.api.ApiError;
import app.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Handlers for adding books to one of the signed-in user's shelves. */
@RestController
public class ShelfBooksController {

  private final ShelfBooksService shelfBooksService;

  public ShelfBooksController(ShelfBooksService shelfBooksService) {
    this.shelfBooksService = shelfBooksService;
  }

  /**
   * Add a book with required title and author to one of the user's shelves; starts as not-read.
   * Rejects missing fields and a full shelf.
   */
  @Operation(
      operationId = "post_api_shelves_by_shelfid_books",
      summary =
          "Add a book with required title and author to one of the user's shelves; starts as"
              + " not-read. Rejects missing fields and a full shelf.")
  @ApiResponse(
      responseCode = "400",
      description = "The title or the author is missing.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "404",
      description = "The shelf does not exist, or belongs to another user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "The shelf already holds the maximum number of books.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/api/shelves/{shelfId}/books")
  public BookResponse postApiShelvesByShelfidBooks(
      @PathVariable("shelfId") String shelfId, @Valid @RequestBody AddBookRequest body) {
    User owner = shelfBooksService.currentUser();
    return shelfBooksService.addBook(owner, shelfId, body.title(), body.author());
  }
}
