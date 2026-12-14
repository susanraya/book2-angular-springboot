package app.books;

/**
 * The body returned by DELETE /api/books/{bookId} on success.
 *
 * @param id the id of the book that was deleted
 */
public record DeleteBookResponse(String id) {}
