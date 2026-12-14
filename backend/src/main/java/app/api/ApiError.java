package app.api;

/**
 * The body returned for every error response across the API.
 *
 * @param code the {@link ErrorCode} constant name identifying the error
 * @param message a short, human-readable description of the error
 */
public record ApiError(String code, String message) {}
