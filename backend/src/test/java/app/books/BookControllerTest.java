package app.books;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import app.model.User;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** Unit tests for AC-025, AC-026: the book controller delegates to the service. */
class BookControllerTest {

  private BookService bookService;
  private BookController bookController;
  private User owner;

  @BeforeEach
  void setUp() {
    bookService = Mockito.mock(BookService.class);
    bookController = new BookController(bookService);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("mara@example.com");
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(owner, null, List.of()));
    when(bookService.currentUser()).thenReturn(owner);
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void testAc025ListsTheSignedInUsersShelfBooks() {
    List<BookResponse> expected =
        List.of(
            new BookResponse("3", "Foundation", "Isaac Asimov", false),
            new BookResponse("2", "Neuromancer", "William Gibson", false),
            new BookResponse("1", "Dune", "Frank Herbert", true));
    when(bookService.listBooks(owner, "301")).thenReturn(expected);

    List<BookResponse> response = bookController.getApiShelvesByShelfidBooks("301");

    assertThat(response).isEqualTo(expected);
  }

  @Test
  void testAc026ListsAnEmptyShelfAsAnEmptyList() {
    when(bookService.listBooks(owner, "500")).thenReturn(List.of());

    List<BookResponse> response = bookController.getApiShelvesByShelfidBooks("500");

    assertThat(response).isEmpty();
  }

  @Test
  void testAc027DelegatesTogglingToTheService() {
    BookResponse expected = new BookResponse("101", "Dune", "Frank Herbert", true);
    when(bookService.toggleRead(owner, "101")).thenReturn(expected);

    BookResponse response = bookController.patchApiBooksByBookidRead("101");

    assertThat(response).isEqualTo(expected);
  }

  @Test
  void testAc028DelegatesTogglingBackToNotReadToTheService() {
    BookResponse expected = new BookResponse("102", "1984", "George Orwell", false);
    when(bookService.toggleRead(owner, "102")).thenReturn(expected);

    BookResponse response = bookController.patchApiBooksByBookidRead("102");

    assertThat(response).isEqualTo(expected);
  }

  @Test
  void testAc029DelegatesDeletionToTheService() {
    DeleteBookResponse expected = new DeleteBookResponse("401");
    when(bookService.deleteBook(owner, "401")).thenReturn(expected);

    DeleteBookResponse response = bookController.deleteApiBooksByBookid("401");

    assertThat(response).isEqualTo(expected);
  }
}
