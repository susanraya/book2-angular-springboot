package app.auth;

/**
 * The body returned by POST /api/auth/sign-up on success.
 *
 * @param id the newly created account's identifier
 * @param email the email address the account was created with
 */
public record SignUpResponse(Long id, String email) {}
