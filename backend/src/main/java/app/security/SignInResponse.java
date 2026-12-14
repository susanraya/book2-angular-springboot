package app.security;

/**
 * The body returned by POST /api/auth/sign-in on success.
 *
 * @param token the opaque session token to send on subsequent requests
 */
public record SignInResponse(String token) {}
