package app.security;

import app.api.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Handlers for sign-in and the session it establishes. */
@RestController("securityAuthController")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  /**
   * Authenticate and establish a server-side session; returns an opaque token in the body. Invalid
   * credentials return a generic error.
   */
  @Operation(
      operationId = "post_api_auth_sign_in",
      summary =
          "Authenticate and establish a server-side session; returns an opaque token in the body."
              + " Invalid credentials return a generic error.")
  @ApiResponse(
      responseCode = "401",
      description =
          "The email or password does not match a registered account. Never indicates which field"
              + " was wrong.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/api/auth/sign-in")
  public SignInResponse postApiAuthSignIn(@Valid @RequestBody SignInRequest body) {
    return authService.signIn(body);
  }
}
