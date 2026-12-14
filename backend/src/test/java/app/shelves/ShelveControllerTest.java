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

/** Unit tests for AC-014, AC-015, AC-016: the shelves controller delegates to the service. */
class ShelveControllerTest {

  private ShelveService shelveService;
  private ShelveController shelveController;
  private User owner;

  @BeforeEach
  void setUp() {
    shelveService = Mockito.mock(ShelveService.class);
    shelveController = new ShelveController(shelveService);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("maria@example.com");
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(owner, null, List.of()));
    when(shelveService.currentUser()).thenReturn(owner);
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void testAc014CreatesAShelfForTheSignedInUser() {
    ShelveResponse expected = new ShelveResponse("100", "To Read", 0L);
    when(shelveService.createShelf(owner, "To Read")).thenReturn(expected);

    ShelveResponse response = shelveController.postApiShelves(new CreateShelveRequest("To Read"));

    assertThat(response).isEqualTo(expected);
  }

  @Test
  void testAc014ListsTheSignedInUsersShelves() {
    ShelveResponse shelf = new ShelveResponse("100", "To Read", 0L);
    when(shelveService.listShelves(owner)).thenReturn(List.of(shelf));

    List<ShelveResponse> response = shelveController.getApiShelves();

    assertThat(response).containsExactly(shelf);
  }
}
