package app.books;

import app.api.ErrorCode;
import app.model.Book;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Lists the books on one of the signed-in user's shelves, newest-first. */
@Service
public class BookService {

  private final ShelveRepository shelveRepository;
  private final BookRepository bookRepository;

  public BookService(ShelveRepository shelveRepository, BookRepository bookRepository) {
    this.shelveRepository = shelveRepository;
    this.bookRepository = bookRepository;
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
   * This owner's books on the given shelf, newest-first, with title, author and read status. An
   * empty shelf returns an empty list. Rejects a shelf id this owner does not have.
   */
  public List<BookResponse> listBooks(User owner, String shelfId) {
    Shelve shelf = findOwnedShelf(shelfId, owner);
    return bookRepository.findByShelfOrderByCreatedAtDesc(shelf).stream()
        .map(BookService::toResponse)
        .toList();
  }

  /**
   * Flips this owner's book between read and not-read. Rejects a book id this owner does not have.
   */
  public BookResponse toggleRead(User owner, String bookId) {
    Book book = findOwnedBook(bookId, owner);
    book.setRead(!Boolean.TRUE.equals(book.getRead()));
    book = bookRepository.save(book);
    return toResponse(book);
  }

  /**
   * Deletes this owner's book, removing it from its shelf. Rejects a book id this owner does not
   * have.
   */
  public DeleteBookResponse deleteBook(User owner, String bookId) {
    Book book = findOwnedBook(bookId, owner);
    bookRepository.delete(book);
    return new DeleteBookResponse(bookId);
  }

  private Book findOwnedBook(String bookId, User owner) {
    Long id = parseId(bookId, ErrorCode.BOOK_NOT_FOUND);
    return bookRepository
        .findByIdAndOwner(id, owner)
        .orElseThrow(ErrorCode.BOOK_NOT_FOUND::toException);
  }

  private Shelve findOwnedShelf(String shelfId, User owner) {
    Long id = parseId(shelfId, ErrorCode.SHELF_NOT_FOUND);
    return shelveRepository
        .findByIdAndOwner(id, owner)
        .orElseThrow(ErrorCode.SHELF_NOT_FOUND::toException);
  }

  private static Long parseId(String raw, ErrorCode notFound) {
    try {
      return Long.valueOf(raw);
    } catch (NumberFormatException e) {
      throw notFound.toException();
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
