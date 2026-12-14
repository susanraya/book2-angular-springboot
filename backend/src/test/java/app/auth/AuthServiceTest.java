package app.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.User;
import app.model.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {

  private UserRepository userRepository;
  private AuthService authService;

  @BeforeEach
  void setUp() {
    userRepository = Mockito.mock(UserRepository.class);
    authService = new AuthService(userRepository);
  }

  @Test
  void testAc001CreatesAccountWithHashedPassword() {
    when(userRepository.findByEmailIgnoreCase("alice.new@example.com"))
        .thenReturn(Optional.empty());
    when(userRepository.save(any(User.class)))
        .thenAnswer(invocation -> {
          User u = invocation.getArgument(0);
          u.setId(1L);
          return u;
        });

    String plainPassword = "Str0ngP@ssw0rd!";
    SignUpResponse response =
        authService.signUp(new SignUpRequest("alice.new@example.com", plainPassword));

    assertThat(response.id()).isEqualTo(1L);
    assertThat(response.email()).isEqualTo("alice.new@example.com");

    ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(captor.capture());
    User saved = captor.getValue();
    assertThat(saved.getPasswordHash()).isNotEqualTo(plainPassword);
    assertThat(saved.getPasswordHash()).doesNotContain(plainPassword);
    assertThat(saved.getPasswordHash()).matches("^\\$2[aby]\\$.{56}$");
  }

  @Test
  void testAc002RejectsDuplicateEmail() {
    when(userRepository.findByEmailIgnoreCase("carol.existing@example.com"))
        .thenReturn(Optional.of(new User()));

    assertThatThrownBy(() ->
            authService.signUp(new SignUpRequest("carol.existing@example.com", "AnyPass123!")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("already registered");
  }
}
