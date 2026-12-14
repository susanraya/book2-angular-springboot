package app.auth;

import app.api.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Handlers for the auth component. */
@RestController
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  /**
   * Create an account with a valid email and password. Rejects a duplicate email or invalid/missing
   * input.
   */
  @Operation(
      operationId = "post_api_auth_sign_up",
      summary =
          "Create an account with a valid email and password. Rejects a duplicate email or"
              + " invalid/missing input.")
  @ApiResponse(
      responseCode = "400",
      description = "The email or password is missing or the email is not a valid format.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "The email is already registered to an account.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/api/auth/sign-up")
  public SignUpResponse postApiAuthSignUp(@Valid @RequestBody SignUpRequest body) {
    return authService.signUp(body);
  }
}
