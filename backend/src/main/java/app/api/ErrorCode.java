package app.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Every error an endpoint of this API can return, with its HTTP status and a short message. */
public enum ErrorCode {
  /** Sign-up was submitted with an email that already belongs to an account. */
  EMAIL_ALREADY_IN_USE(HttpStatus.CONFLICT, "This email is already registered to an account."),

  /** The request body failed validation (missing or malformed fields). */
  VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "The request contains invalid or missing input.");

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
    return new ResponseStatusException(status, message);
  }
}
