package app.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class AuthControllerTest {

  @Test
  void testAc001ReturnsResponseFromService() {
    AuthService authService = Mockito.mock(AuthService.class);
    SignUpResponse expected = new SignUpResponse(1L, "alice.new@example.com");
    when(authService.signUp(any(SignUpRequest.class))).thenReturn(expected);

    AuthController controller = new AuthController(authService);
    SignUpResponse actual =
        controller.postApiAuthSignUp(new SignUpRequest("alice.new@example.com", "Str0ngP@ssw0rd!"));

    assertThat(actual).isEqualTo(expected);
  }
}
