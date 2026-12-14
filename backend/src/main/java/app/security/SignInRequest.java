package app.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The body of POST /api/auth/sign-in.
 *
 * @param email the account's email address
 * @param password the account's password, checked against the stored secure hash
 */
public record SignInRequest(
    @NotBlank @Size(max = 320) String email, @NotBlank @Size(max = 255) String password) {}
