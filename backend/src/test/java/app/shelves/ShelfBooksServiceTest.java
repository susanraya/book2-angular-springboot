package app.shelves;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import app.api.ApiException;
import app.api.ErrorCode;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** Unit tests for AC-022, AC-023, AC-024: adding a book to a shelf. */
class ShelfBooksServiceTest {

  private ShelveRepository shelveRepository;
  private BookRepository bookRepository;
  private ShelfBooksService shelfBooksService;
  private User owner;
  private Shelve shelf;

  @BeforeEach
  void setUp() {
    shelveRepository = Mockito.mock(ShelveRepository.class);
    bookRepository = Mockito.mock(BookRepository.class);
    shelfBooksService = new ShelfBooksService(shelveRepository, bookRepository, 50L);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("alice@example.com");
    shelf = new Shelve();
    shelf.setId(301L);
    shelf.setOwner(owner);
    shelf.setName("Fantasy");
  }

  @Test
  void testAc022AddsABookToANonFullShelfAsNotRead() {
    when(shelveRepository.findByIdAndOwner(301L, owner)).thenReturn(Optional.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(0L);
    when(bookRepository.save(any()))
        .thenAnswer(invocation -> {
          app.model.Book book = invocation.getArgument(0);
          book.setId(900L);
          return book;
        });

    BookResponse response = shelfBooksService.addBook(owner, "301", "The Hobbit", "J.R.R. Tolkien");

    assertThat(response.id()).isEqualTo("900");
    assertThat(response.title()).isEqualTo("The Hobbit");
    assertThat(response.author()).isEqualTo("J.R.R. Tolkien");
    assertThat(response.read()).isFalse();
  }

  @Test
  void testAc022AddsTheFiftiethBookWhenShelfHasFortyNine() {
    when(shelveRepository.findByIdAndOwner(600L, owner)).thenReturn(Optional.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(49L);
    when(bookRepository.save(any()))
        .thenAnswer(invocation -> {
          app.model.Book book = invocation.getArgument(0);
          book.setId(901L);
          return book;
        });

    BookResponse response = shelfBooksService.addBook(owner, "600", "Book 50", "Final Author");

    assertThat(response.title()).isEqualTo("Book 50");
  }

  @Test
  void testAc022RejectsAShelfOwnedByAnotherUserAsNotFound() {
    when(shelveRepository.findByIdAndOwner(700L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> shelfBooksService.addBook(owner, "700", "Intruder Book", "Someone Else"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.SHELF_NOT_FOUND);
  }

  @Test
  void testAc023RejectsAMissingTitle() {
    assertThatThrownBy(() -> shelfBooksService.addBook(owner, "401", "", "Agatha Christie"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.VALIDATION_ERROR);
  }

  @Test
  void testAc023RejectsAMissingAuthor() {
    assertThatThrownBy(() -> shelfBooksService.addBook(owner, "402", "1984", ""))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.VALIDATION_ERROR);
  }

  @Test
  void testAc024RejectsAFullShelf() {
    when(shelveRepository.findByIdAndOwner(500L, owner)).thenReturn(Optional.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(50L);

    assertThatThrownBy(() -> shelfBooksService.addBook(owner, "500", "Book 51", "New Author"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.SHELF_FULL);
  }
}
