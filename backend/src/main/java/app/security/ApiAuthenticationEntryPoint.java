package app.security;

import app.api.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Answers every request Spring Security rejects for lacking a valid session with the same {@link
 * app.api.ApiError} body every other endpoint uses, instead of the servlet container's default
 * error page.
 */
@Component
public class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {

  @Override
  public void commence(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
      throws IOException {
    ErrorCode code = ErrorCode.SESSION_INVALID;
    response.setStatus(code.getStatus().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response
        .getWriter()
        .write(
            "{\"code\":\""
                + code.name()
                + "\",\"message\":\""
                + code.getMessage().replace("\"", "\\\"")
                + "\"}");
  }
}
