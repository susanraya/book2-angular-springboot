package app.api;

/**
 * The body returned by GET /api/me on success.
 *
 * @param id the signed-in user's identifier
 * @param email the signed-in user's email address
 */
public record MeResponse(Long id, String email) {}
