package app.api;

import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Turns every endpoint's thrown error into the one {@link ApiError} body, instead of relying on the
 * servlet container's default error page (which a test client does not always follow).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

  /** A declared {@link ErrorCode}, raised through {@link ErrorCode#toException()}. */
  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiError> handleApiException(ApiException ex) {
    ErrorCode code = ex.getCode();
    return ResponseEntity.status(code.getStatus())
        .body(new ApiError(code.name(), code.getMessage()));
  }

  /** A {@code @Valid} request body that failed its Jakarta Validation constraints. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
    String detail =
        ex.getBindingResult().getFieldErrors().stream()
            .map(fieldError -> fieldError.getField() + " " + fieldError.getDefaultMessage())
            .collect(Collectors.joining("; "));
    String message = detail.isBlank() ? ErrorCode.VALIDATION_ERROR.getMessage() : detail;
    return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.getStatus())
        .body(new ApiError(ErrorCode.VALIDATION_ERROR.name(), message));
  }

  /** Any other status thrown directly by a handler. */
  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<ApiError> handleResponseStatus(ResponseStatusException ex) {
    String message = ex.getReason() != null ? ex.getReason() : ex.getStatusCode().toString();
    return ResponseEntity.status(ex.getStatusCode())
        .body(new ApiError(ex.getStatusCode().toString(), message));
  }
}
