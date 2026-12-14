package app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.api.ApiController;
import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.web.server.ResponseStatusException;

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

  private Session liveSession(String token) {
    Session session = new Session();
    session.setToken(token);
    session.setUser(new User());
    session.setCreatedAt(LocalDateTime.now());
    session.setLastActiveAt(LocalDateTime.now());
    session.setExpiresAt(LocalDateTime.now().plusMinutes(60));
    session.setRevoked(false);
    return session;
  }

  @Test
  void testAc006RevokesTheSessionOnSignOut() {
    String token = "live-token";
    Session session = liveSession(token);
    when(sessionRepository.findByToken(token)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    apiController.postApiAuthSignOut(requestWithBearer(token));

    ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(captor.capture());
    assertThat(captor.getValue().getRevoked()).isTrue();
  }

  @Test
  void testAc006RejectsSignOutWithAMissingToken() {
    assertThatThrownBy(() -> apiController.postApiAuthSignOut(requestWithBearer(null)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  @Test
  void testAc006RejectsSignOutWithAnUnknownToken() {
    when(sessionRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> apiController.postApiAuthSignOut(requestWithBearer("unknown-token")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  @Test
  void testAc006RejectsASecondSignOutWithTheSameAlreadyRevokedToken() {
    String token = "revoked-token";
    Session session = liveSession(token);
    session.setRevoked(true);
    when(sessionRepository.findByToken(token)).thenReturn(Optional.of(session));

    assertThatThrownBy(() -> apiController.postApiAuthSignOut(requestWithBearer(token)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }

  @Test
  void testAc007RejectsSignOutWithATokenExpiredFromInactivity() {
    String token = "expired-token";
    Session session = liveSession(token);
    session.setExpiresAt(LocalDateTime.now().minusMinutes(1));
    when(sessionRepository.findByToken(token)).thenReturn(Optional.of(session));

    assertThatThrownBy(() -> apiController.postApiAuthSignOut(requestWithBearer(token)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("invalid or has expired");
  }
}
