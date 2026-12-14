package app.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import app.model.UserRepository;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {

  private UserRepository userRepository;
  private SessionRepository sessionRepository;
  private AuthService authService;

  @BeforeEach
  void setUp() {
    userRepository = Mockito.mock(UserRepository.class);
    sessionRepository = Mockito.mock(SessionRepository.class);
    authService = new AuthService(userRepository, sessionRepository, 60L, 0L);
  }

  private User userWithPassword(String email, String plainPassword) {
    User user = new User();
    user.setId(1L);
    user.setEmail(email);
    user.setPasswordHash(new BCryptPasswordEncoder().encode(plainPassword));
    return user;
  }

  @Test
  void testAc004SignsInWithCorrectCredentialsAndIssuesASessionToken() {
    String email = "luis@example.com";
    String password = "Str0ngP@ss1";
    User user = userWithPassword(email, password);
    when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(user));
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SignInResponse response = authService.signIn(new SignInRequest(email, password));

    assertThat(response.token()).isNotBlank();

    ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(captor.capture());
    Session saved = captor.getValue();
    assertThat(saved.getUser()).isEqualTo(user);
    assertThat(saved.getToken()).isEqualTo(response.token());
    assertThat(saved.getRevoked()).isFalse();
    assertThat(saved.getExpiresAt()).isAfter(saved.getCreatedAt());
  }

  @Test
  void testAc009UsesTheConfiguredSecondsLifetimeWhenSet() {
    String email = "luis@example.com";
    String pw = "Str0ngP@ss1";
    User user = userWithPassword(email, pw);
    when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(user));
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    AuthService shortLivedAuthService = new AuthService(userRepository, sessionRepository, 60L, 2L);

    shortLivedAuthService.signIn(new SignInRequest(email, pw));

    ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(captor.capture());
    Session saved = captor.getValue();
    assertThat(Duration.between(saved.getCreatedAt(), saved.getExpiresAt()).getSeconds())
        .isEqualTo(2L);
  }

  @Test
  void testAc009FallsBackToTheMinutesLifetimeWhenSecondsIsNotConfigured() {
    String email = "luis@example.com";
    String pw = "Str0ngP@ss1";
    User user = userWithPassword(email, pw);
    when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(user));
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    AuthService minutesAuthService = new AuthService(userRepository, sessionRepository, 1L, 0L);

    minutesAuthService.signIn(new SignInRequest(email, pw));

    ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(captor.capture());
    Session saved = captor.getValue();
    assertThat(Duration.between(saved.getCreatedAt(), saved.getExpiresAt()).toMinutes())
        .isEqualTo(1L);
  }

  @Test
  void testAc005RejectsAWrongPasswordWithAGenericError() {
    String email = "luis@example.com";
    User user = userWithPassword(email, "Str0ngP@ss1");
    when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(user));

    assertThatThrownBy(() -> authService.signIn(new SignInRequest(email, "WrongPass1!")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("incorrect");
  }

  @Test
  void testAc005RejectsAnUnregisteredEmailWithTheSameGenericError() {
    when(userRepository.findByEmailIgnoreCase("nouser@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> authService.signIn(new SignInRequest("nouser@example.com", "Whatever123!")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("incorrect");
  }
}
