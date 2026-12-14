package app.api;

import org.springframework.web.server.ResponseStatusException;

/**
 * A {@link ResponseStatusException} that also carries the {@link ErrorCode} it was built from, so
 * the global handler can report that code's name in the error body.
 */
public class ApiException extends ResponseStatusException {

  private final ErrorCode code;

  public ApiException(ErrorCode code) {
    super(code.getStatus(), code.getMessage());
    this.code = code;
  }

  public ErrorCode getCode() {
    return code;
  }
}
