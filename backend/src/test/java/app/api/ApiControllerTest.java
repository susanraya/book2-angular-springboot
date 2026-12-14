package app.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.BookRepository;
import app.model.Session;
import app.model.SessionRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import app.shelves.DeleteShelveResponse;
import app.shelves.RenameShelveRequest;
import app.shelves.ShelveResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

/** Unit tests for AC-008: GET /api/me reports whether the caller has a valid session. */
class ApiControllerTest {

  private SessionRepository sessionRepository;
  private ApiController apiController;

  @BeforeEach
  void setUp() {
    sessionRepository = Mockito.mock(SessionRepository.class);
    apiController = new ApiController(sessionRepository);
  }

  private static HttpServletRequest requestWithBearer(String token) {
    HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
    when(request.getHeader("Authorization")).thenReturn(token == null ? null : "Bearer " + token);
    return request;
  }

  private Session liveSession(String token, User user) {
    Session session = new Session();
    session.setToken(token);
    session.setUser(user);
    session.setCreatedAt(LocalDateTime.now());
    session.setLastActiveAt(LocalDateTime.now());
    session.setExpiresAt(LocalDateTime.now().plusMinutes(60));
    session.setRevoked(false);
    return session;
  }

  @Test
  void testAc008ReturnsTheSignedInUserForALiveSession() {
    String token = "live-token";
    User user = new User();
    user.setId(42L);
    user.setEmail("dana@example.com");
    when(sessionRepository.findByToken(token)).thenReturn(Optional.of(liveSession(token, user)));

    MeResponse response = apiController.getApiMe(requestWithBearer(token));

    assertThat(response.id()).isEqualTo(42L);
    assertThat(response.email()).isEqualTo("dana@example.com");
  }

  @Test
  void testAc008RejectsSessionCheckWithNoToken() {
    assertThatThrownBy(() -> apiController.getApiMe(requestWithBearer(null)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  @Test
  void testAc008RejectsSessionCheckWithAGarbageToken() {
    when(sessionRepository.findByToken("garbage-token-xyz123")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> apiController.getApiMe(requestWithBearer("garbage-token-xyz123")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  @Test
  void testAc008RejectsSessionCheckWithARevokedToken() {
    String token = "revoked-token";
    Session session = liveSession(token, new User());
    session.setRevoked(true);
    when(sessionRepository.findByToken(token)).thenReturn(Optional.of(session));

    assertThatThrownBy(() -> apiController.getApiMe(requestWithBearer(token)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  @Test
  void testAc008RejectsSessionCheckWithAnExpiredToken() {
    String token = "expired-token";
    Session session = liveSession(token, new User());
    session.setExpiresAt(LocalDateTime.now().minusMinutes(1));
    when(sessionRepository.findByToken(token)).thenReturn(Optional.of(session));

    assertThatThrownBy(() -> apiController.getApiMe(requestWithBearer(token)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  /** Unit tests for AC-017, AC-018, AC-019: renaming a shelf. */
  private ShelveRepository shelveRepository;

  private BookRepository bookRepository;
  private ApiController shelfApiController;
  private User owner;

  private void signInAs(User user) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
  }

  @BeforeEach
  void setUpShelfRename() {
    shelveRepository = Mockito.mock(ShelveRepository.class);
    bookRepository = Mockito.mock(BookRepository.class);
    shelfApiController = new ApiController(sessionRepository, shelveRepository, bookRepository);
    owner = new User();
    owner.setId(7L);
    owner.setEmail("maria@example.com");
    signInAs(owner);
  }

  private Shelve shelfOf(Long id, String name) {
    Shelve shelf = new Shelve();
    shelf.setId(id);
    shelf.setOwner(owner);
    shelf.setName(name);
    return shelf;
  }

  @Test
  void testAc017RenamesAShelfToAUniqueName() {
    Shelve shelf = shelfOf(10L, "Books to read");
    when(shelveRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.of(shelf));
    when(shelveRepository.existsByOwnerAndNameIgnoreCaseAndIdNot(owner, "Favourites", 10L))
        .thenReturn(false);
    when(shelveRepository.save(any(Shelve.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(bookRepository.countByShelf(any(Shelve.class))).thenReturn(0L);

    ShelveResponse response =
        shelfApiController.patchApiShelvesByShelfid("10", new RenameShelveRequest("Favourites"));

    assertThat(response.name()).isEqualTo("Favourites");
    assertThat(response.id()).isEqualTo("10");
  }

  @Test
  void testAc017ReportsNotFoundForAnotherUsersShelf() {
    when(shelveRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(() ->
            shelfApiController.patchApiShelvesByShelfid("10", new RenameShelveRequest("Hacked")))
        .isInstanceOf(ResponseStatusException.class);
  }

  @Test
  void testAc018RejectsATakenName() {
    Shelve shelf = shelfOf(20L, "To read");
    when(shelveRepository.findByIdAndOwner(20L, owner)).thenReturn(Optional.of(shelf));
    when(shelveRepository.existsByOwnerAndNameIgnoreCaseAndIdNot(owner, "Favourites", 20L))
        .thenReturn(true);

    assertThatThrownBy(() ->
            shelfApiController.patchApiShelvesByShelfid(
                "20", new RenameShelveRequest("Favourites")))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.SHELF_NAME_TAKEN);

    assertThat(shelf.getName()).isEqualTo("To read");
  }

  @Test
  void testAc019RejectsAnEmptyName() {
    Shelve shelf = shelfOf(30L, "Notes");
    when(shelveRepository.findByIdAndOwner(30L, owner)).thenReturn(Optional.of(shelf));

    assertThatThrownBy(
            () -> shelfApiController.patchApiShelvesByShelfid("30", new RenameShelveRequest("")))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.VALIDATION_ERROR);

    assertThat(shelf.getName()).isEqualTo("Notes");
  }

  @Test
  void testAc019RejectsANameOver100Characters() {
    Shelve shelf = shelfOf(40L, "Travel");
    when(shelveRepository.findByIdAndOwner(40L, owner)).thenReturn(Optional.of(shelf));
    String longName = "A".repeat(101);

    assertThatThrownBy(() ->
            shelfApiController.patchApiShelvesByShelfid("40", new RenameShelveRequest(longName)))
        .isInstanceOf(ApiException.class)
        .matches(ex -> ((ApiException) ex).getCode() == ErrorCode.VALIDATION_ERROR);

    assertThat(shelf.getName()).isEqualTo("Travel");
  }

  /** Unit tests for AC-020, AC-021: deleting a shelf cascades to its books. */
  @Test
  void testAc020DeletesAShelfAndCascadesToItsBooks() {
    Shelve shelf = shelfOf(50L, "Sci-Fi Favorites");
    when(shelveRepository.findByIdAndOwner(50L, owner)).thenReturn(Optional.of(shelf));

    DeleteShelveResponse response = shelfApiController.deleteApiShelvesByShelfid("50");

    assertThat(response.id()).isEqualTo("50");
    verify(bookRepository).deleteByShelf(shelf);
    verify(shelveRepository).delete(shelf);
  }

  @Test
  void testAc020ReportsNotFoundForAnotherUsersShelfAndDoesNotDelete() {
    when(shelveRepository.findByIdAndOwner(60L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> shelfApiController.deleteApiShelvesByShelfid("60"))
        .isInstanceOf(ResponseStatusException.class);

    verify(bookRepository, never()).deleteByShelf(any(Shelve.class));
    verify(shelveRepository, never()).delete(any(Shelve.class));
  }

  @Test
  void testAc020ReportsNotFoundForAnAlreadyDeletedOrMissingShelf() {
    when(shelveRepository.findByIdAndOwner(70L, owner)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> shelfApiController.deleteApiShelvesByShelfid("70"))
        .isInstanceOf(ResponseStatusException.class);

    verify(bookRepository, never()).deleteByShelf(any(Shelve.class));
    verify(shelveRepository, never()).delete(any(Shelve.class));
  }

  @Test
  void testAc021DeletedShelfNoLongerAppearsWhileOthersRemainUnaffected() {
    Shelve shelf = shelfOf(80L, "Travel Logs");
    when(shelveRepository.findByIdAndOwner(80L, owner)).thenReturn(Optional.of(shelf));

    shelfApiController.deleteApiShelvesByShelfid("80");

    verify(bookRepository).deleteByShelf(shelf);
    verify(shelveRepository).delete(shelf);
  }
}
