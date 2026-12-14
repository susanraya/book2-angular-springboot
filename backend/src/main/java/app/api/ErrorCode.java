package app.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Every error an endpoint of this API can return, with its HTTP status and a short message. */
public enum ErrorCode {
  /** Sign-up was submitted with an email that already belongs to an account. */
  EMAIL_ALREADY_IN_USE(HttpStatus.CONFLICT, "This email is already registered to an account."),

  /** The request body failed validation (missing or malformed fields). */
  VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "The request contains invalid or missing input."),

  /**
   * Sign-in was submitted with an email/password pair that does not match a registered account.
   * Deliberately generic: it never reveals whether the email or the password was wrong.
   */
  INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "The email or password is incorrect."),

  /**
   * The session token on the request is missing, was revoked by sign-out, or has expired from
   * inactivity beyond its configured lifetime.
   */
  SESSION_INVALID(HttpStatus.UNAUTHORIZED, "The session is invalid or has expired."),

  /** Shelf creation (or rename) was submitted with a name the user already has a shelf with. */
  SHELF_NAME_TAKEN(HttpStatus.CONFLICT, "You already have a shelf with this name."),

  /** The shelf id does not exist, or belongs to another user. */
  SHELF_NOT_FOUND(HttpStatus.NOT_FOUND, "Shelf not found."),

  /** The shelf already holds MAX_BOOKS_PER_SHELF books; another book cannot be added to it. */
  SHELF_FULL(HttpStatus.CONFLICT, "This shelf is full."),

  /** The book id does not exist, or belongs to another user's shelf. */
  BOOK_NOT_FOUND(HttpStatus.NOT_FOUND, "Book not found.");

  private final HttpStatus status;
  private final String message;

  ErrorCode(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  public HttpStatus getStatus() {
    return status;
  }

  public String getMessage() {
    return message;
  }

  /** Builds a {@link ResponseStatusException} carrying this error's status and message. */
  public ResponseStatusException toException() {
    return new ApiException(this);
  }
}
