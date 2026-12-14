package app.books;

/**
 * A book as returned by the shelf's books listing endpoint.
 *
 * @param id the book's identifier
 * @param title the book's title
 * @param author the book's author
 * @param read whether the book has been marked as read
 */
public record BookResponse(String id, String title, String author, boolean read) {}
