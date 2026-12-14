package app.shelves;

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

/** Unit tests for AC-022, AC-023, AC-024: the shelf-books controller delegates to the service. */
class ShelfBooksControllerTest {

  private ShelfBooksService shelfBooksService;
  private ShelfBooksController shelfBooksController;
  private User owner;

  @BeforeEach
  void setUp() {
    shelfBooksService = Mockito.mock(ShelfBooksService.class);
    shelfBooksController = new ShelfBooksController(shelfBooksService);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("alice@example.com");
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(owner, null, List.of()));
    when(shelfBooksService.currentUser()).thenReturn(owner);
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void testAc022AddsABookForTheSignedInUser() {
    BookResponse expected = new BookResponse("900", "The Hobbit", "J.R.R. Tolkien", false);
    when(shelfBooksService.addBook(owner, "301", "The Hobbit", "J.R.R. Tolkien"))
        .thenReturn(expected);

    BookResponse response =
        shelfBooksController.postApiShelvesByShelfidBooks(
            "301", new AddBookRequest("The Hobbit", "J.R.R. Tolkien"));

    assertThat(response).isEqualTo(expected);
  }
}
