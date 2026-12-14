package app.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The body of POST /api/auth/sign-up.
 *
 * @param email the visitor's email address, must be a valid format and not already registered
 * @param password the visitor's chosen password, stored only as a secure hash
 */
public record SignUpRequest(
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Size(min = 1, max = 255) String password) {}
