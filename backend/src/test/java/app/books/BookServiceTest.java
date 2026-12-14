package app.books;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import app.api.ApiException;
import app.api.ErrorCode;
import app.model.Book;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** Unit tests for AC-025, AC-026: listing a shelf's books newest-first. */
class BookServiceTest {

  private ShelveRepository shelveRepository;
  private BookRepository bookRepository;
  private BookService bookService;
  private User owner;
  private Shelve shelf;

  @BeforeEach
  void setUp() {
    shelveRepository = Mockito.mock(ShelveRepository.class);
    bookRepository = Mockito.mock(BookRepository.class);
    bookService = new BookService(shelveRepository, bookRepository);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("mara@example.com");
    shelf = new Shelve();
    shelf.setId(301L);
    shelf.setOwner(owner);
    shelf.setName("Sci-Fi Favorites");
  }

  private static Book book(long id, String title, String author, boolean read) {
    Book book = new Book();
    book.setId(id);
    book.setTitle(title);
    book.setAuthor(author);
    book.setRead(read);
    book.setCreatedAt(LocalDateTime.now());
    return book;
  }

  @Test
  void testAc025ListsBooksNewestFirstWithTitleAuthorAndReadStatus() {
    when(shelveRepository.findByIdAndOwner(301L, owner)).thenReturn(Optional.of(shelf));
    Book foundation = book(3L, "Foundation", "Isaac Asimov", false);
    Book neuromancer = book(2L, "Neuromancer", "William Gibson", false);
    Book dune = book(1L, "Dune", "Frank Herbert", true);
    when(bookRepository.findByShelfOrderByCreatedAtDesc(shelf))
        .thenReturn(List.of(foundation, neuromancer, dune));

    List<BookResponse> response = bookService.listBooks(owner, "301");

    assertThat(response)
        .containsExactly(
            new BookResponse("3", "Foundation", "Isaac Asimov", false),
            new BookResponse("2", "Neuromancer", "William Gibson", false),
            new BookResponse("1", "Dune", "Frank Herbert", true));
  }

  @Test
  void testAc026ReturnsAnEmptyListForAShelfWithNoBooks() {
    when(shelveRepository.findByIdAndOwner(500L, owner)).thenReturn(Optional.of(shelf));
    when(bookRepository.findByShelfOrderByCreatedAtDesc(shelf)).thenReturn(List.of());

    List<BookResponse> response = bookService.listBooks(owner, "500");

    assertThat(response).isEmpty();
  }

  @Test
  void testAc025RejectsAShelfOwnedByAnotherUserAsNotFound() {
    when(shelveRepository.findByIdAndOwner(700L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> bookService.listBooks(owner, "700"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.SHELF_NOT_FOUND);
  }

  @Test
  void testAc027TogglesANotReadBookToRead() {
    Book dune = book(101L, "Dune", "Frank Herbert", false);
    when(bookRepository.findByIdAndOwner(101L, owner)).thenReturn(Optional.of(dune));
    when(bookRepository.save(dune)).thenReturn(dune);

    BookResponse response = bookService.toggleRead(owner, "101");

    assertThat(response.read()).isTrue();
    assertThat(dune.getRead()).isTrue();
  }

  @Test
  void testAc028TogglesAReadBookToNotRead() {
    Book orwell = book(102L, "1984", "George Orwell", true);
    when(bookRepository.findByIdAndOwner(102L, owner)).thenReturn(Optional.of(orwell));
    when(bookRepository.save(orwell)).thenReturn(orwell);

    BookResponse response = bookService.toggleRead(owner, "102");

    assertThat(response.read()).isFalse();
    assertThat(orwell.getRead()).isFalse();
  }

  @Test
  void testAc027RejectsABookOwnedByAnotherUserAsNotFound() {
    when(bookRepository.findByIdAndOwner(200L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> bookService.toggleRead(owner, "200"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.BOOK_NOT_FOUND);
  }

  @Test
  void testAc027RejectsANonNumericBookIdAsNotFound() {
    assertThatThrownBy(() -> bookService.toggleRead(owner, "not-a-number"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.BOOK_NOT_FOUND);
  }

  @Test
  void testAc029DeletesAnOwnedBook() {
    Book dune = book(401L, "Dune", "Frank Herbert", false);
    when(bookRepository.findByIdAndOwner(401L, owner)).thenReturn(Optional.of(dune));

    DeleteBookResponse response = bookService.deleteBook(owner, "401");

    assertThat(response).isEqualTo(new DeleteBookResponse("401"));
    Mockito.verify(bookRepository).delete(dune);
  }

  @Test
  void testAc029RejectsABookOwnedByAnotherUserAsNotFound() {
    when(bookRepository.findByIdAndOwner(410L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> bookService.deleteBook(owner, "410"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.BOOK_NOT_FOUND);
    Mockito.verify(bookRepository, Mockito.never()).delete(Mockito.any());
  }

  @Test
  void testAc029RejectsANonNumericBookIdAsNotFound() {
    assertThatThrownBy(() -> bookService.deleteBook(owner, "not-a-number"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.BOOK_NOT_FOUND);
  }
}
