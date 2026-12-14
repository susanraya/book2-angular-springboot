package app.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class AuthControllerTest {

  @Test
  void testAc004ReturnsTheSessionTokenFromTheService() {
    AuthService authService = Mockito.mock(AuthService.class);
    SignInResponse expected = new SignInResponse("a-fresh-opaque-token");
    when(authService.signIn(any(SignInRequest.class))).thenReturn(expected);

    AuthController controller = new AuthController(authService);
    SignInResponse actual =
        controller.postApiAuthSignIn(new SignInRequest("luis@example.com", "Str0ngP@ss1"));

    assertThat(actual).isEqualTo(expected);
  }
}
