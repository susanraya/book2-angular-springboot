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
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** Unit tests for AC-014, AC-015, AC-016: shelf creation and listing. */
class ShelveServiceTest {

  private ShelveRepository shelveRepository;
  private BookRepository bookRepository;
  private ShelveService shelveService;
  private User owner;

  @BeforeEach
  void setUp() {
    shelveRepository = Mockito.mock(ShelveRepository.class);
    bookRepository = Mockito.mock(BookRepository.class);
    shelveService = new ShelveService(shelveRepository, bookRepository);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("maria@example.com");
  }

  @Test
  void testAc014CreatesAShelfWithAUniqueName() {
    when(shelveRepository.existsByOwnerAndNameIgnoreCase(owner, "To Read")).thenReturn(false);
    when(shelveRepository.save(any(Shelve.class)))
        .thenAnswer(invocation -> {
          Shelve shelf = invocation.getArgument(0);
          shelf.setId(100L);
          return shelf;
        });
    when(bookRepository.countByShelf(any(Shelve.class))).thenReturn(0L);

    ShelveResponse response = shelveService.createShelf(owner, "To Read");

    assertThat(response.id()).isEqualTo("100");
    assertThat(response.name()).isEqualTo("To Read");
    assertThat(response.bookCount()).isEqualTo(0L);
  }

  @Test
  void testAc015RejectsATakenName() {
    when(shelveRepository.existsByOwnerAndNameIgnoreCase(owner, "To Read")).thenReturn(true);

    assertThatThrownBy(() -> shelveService.createShelf(owner, "To Read"))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.SHELF_NAME_TAKEN);
  }

  @Test
  void testAc016RejectsAnEmptyName() {
    assertThatThrownBy(() -> shelveService.createShelf(owner, ""))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.VALIDATION_ERROR);
  }

  @Test
  void testAc016RejectsANameOver100Characters() {
    String name = "A".repeat(101);

    assertThatThrownBy(() -> shelveService.createShelf(owner, name))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.VALIDATION_ERROR);
  }

  @Test
  void testAc014ListsOnlyThisOwnersShelves() {
    Shelve shelf = new Shelve();
    shelf.setId(5L);
    shelf.setOwner(owner);
    shelf.setName("To Read");
    when(shelveRepository.findByOwnerOrderByCreatedAtDesc(owner)).thenReturn(List.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(3L);

    List<ShelveResponse> shelves = shelveService.listShelves(owner);

    assertThat(shelves).hasSize(1);
    assertThat(shelves.get(0).name()).isEqualTo("To Read");
    assertThat(shelves.get(0).bookCount()).isEqualTo(3L);
  }
}
