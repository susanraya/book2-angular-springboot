package app.security;

import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads the {@code Authorization: Bearer <token>} header, resolves it to its session and, when that
 * session is live, puts the signed-in {@link User} in the security context so a later handler can
 * tell who is calling. A missing, unknown, expired or revoked token simply leaves the request
 * anonymous; the endpoint that requires a session is the one that reports it.
 */
public class TokenAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";

  private final SessionRepository sessionRepository;

  public TokenAuthenticationFilter(SessionRepository sessionRepository) {
    this.sessionRepository = sessionRepository;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith(BEARER_PREFIX)) {
      String token = header.substring(BEARER_PREFIX.length()).trim();
      resolveUser(token)
          .ifPresent(user -> {
            var authentication = new UsernamePasswordAuthenticationToken(user, null, List.of());
            SecurityContextHolder.getContext().setAuthentication(authentication);
          });
    }
    filterChain.doFilter(request, response);
  }

  private Optional<User> resolveUser(String token) {
    return sessionRepository
        .findByToken(token)
        .filter(session -> !Boolean.TRUE.equals(session.getRevoked()))
        .filter(session -> session.getExpiresAt().isAfter(LocalDateTime.now()))
        .map(Session::getUser);
  }
}
