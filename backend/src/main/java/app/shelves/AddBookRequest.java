package app.shelves;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The body of POST /api/shelves/{shelfId}/books.
 *
 * @param title the book's title, required and non-blank
 * @param author the book's author, required and non-blank
 */
public record AddBookRequest(
    @NotBlank @Size(max = 255) String title, @NotBlank @Size(max = 255) String author) {}
