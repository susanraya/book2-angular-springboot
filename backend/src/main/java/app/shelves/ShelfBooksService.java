package app.shelves;

import app.api.ErrorCode;
import app.model.Book;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Adds books to the signed-in user's shelves, enforcing required fields and shelf capacity. */
@Service
public class ShelfBooksService {

  private final ShelveRepository shelveRepository;
  private final BookRepository bookRepository;
  private final long maxBooksPerShelf;

  public ShelfBooksService(
      ShelveRepository shelveRepository,
      BookRepository bookRepository,
      @Value("${app.shelves.max-books-per-shelf:50}") long maxBooksPerShelf) {
    this.shelveRepository = shelveRepository;
    this.bookRepository = bookRepository;
    this.maxBooksPerShelf = maxBooksPerShelf;
  }

  /** The signed-in user the current request was authenticated as. */
  User currentUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    if (principal instanceof User user) {
      return user;
    }
    throw ErrorCode.SESSION_INVALID.toException();
  }

  /**
   * Add a book with this title and author to one of this owner's shelves. Rejects a missing
   * title/author, a shelf the owner does not have, and a shelf already at {@code
   * MAX_BOOKS_PER_SHELF}.
   */
  public BookResponse addBook(User owner, String shelfId, String title, String author) {
    if (title == null || title.isBlank() || author == null || author.isBlank()) {
      throw ErrorCode.VALIDATION_ERROR.toException();
    }
    Shelve shelf = findOwnedShelf(shelfId, owner);
    if (bookRepository.countByShelf(shelf) >= maxBooksPerShelf) {
      throw ErrorCode.SHELF_FULL.toException();
    }
    Book book = new Book();
    book.setShelf(shelf);
    book.setTitle(title);
    book.setAuthor(author);
    book.setRead(false);
    book.setCreatedAt(LocalDateTime.now());
    book = bookRepository.save(book);
    return toResponse(book);
  }

  private Shelve findOwnedShelf(String shelfId, User owner) {
    Long id = parseId(shelfId);
    return shelveRepository
        .findByIdAndOwner(id, owner)
        .orElseThrow(ErrorCode.SHELF_NOT_FOUND::toException);
  }

  private static Long parseId(String raw) {
    try {
      return Long.valueOf(raw);
    } catch (NumberFormatException e) {
      throw ErrorCode.SHELF_NOT_FOUND.toException();
    }
  }

  private static BookResponse toResponse(Book book) {
    return new BookResponse(
        String.valueOf(book.getId()),
        book.getTitle(),
        book.getAuthor(),
        Boolean.TRUE.equals(book.getRead()));
  }
}
