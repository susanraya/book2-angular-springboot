package app.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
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
}
