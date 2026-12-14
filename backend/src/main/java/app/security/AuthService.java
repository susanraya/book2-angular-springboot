package app.security;

import app.api.ErrorCode;
import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import app.model.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Verifies an email/password pair against the stored secure hash and, on success, establishes a
 * server-side session with a fresh opaque token.
 */
@Service("securityAuthService")
public class AuthService {

  private static final SecureRandom TOKEN_SOURCE = new SecureRandom();

  private final UserRepository userRepository;
  private final SessionRepository sessionRepository;
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
  private final long sessionLifetimeSeconds;

  /**
   * @param sessionTimeoutMinutes the session's inactivity lifetime, in minutes; the long-standing
   *     setting, too coarse-grained for the test suite's short-lived sessions
   * @param sessionInactivityTimeoutSeconds the same lifetime in seconds; when positive it takes
   *     precedence over {@code sessionTimeoutMinutes} so the lifetime can be configured below a
   *     minute (AC-009)
   */
  public AuthService(
      UserRepository userRepository,
      SessionRepository sessionRepository,
      @Value("${SESSION_TIMEOUT_MINUTES:60}") long sessionTimeoutMinutes,
      @Value("${SESSION_INACTIVITY_TIMEOUT_SECONDS:0}") long sessionInactivityTimeoutSeconds) {
    this.userRepository = userRepository;
    this.sessionRepository = sessionRepository;
    this.sessionLifetimeSeconds =
        sessionInactivityTimeoutSeconds > 0
            ? sessionInactivityTimeoutSeconds
            : sessionTimeoutMinutes * 60;
  }

  /**
   * Authenticates the given email/password pair and, on success, establishes a new session.
   *
   * @throws org.springframework.web.server.ResponseStatusException with {@link
   *     ErrorCode#INVALID_CREDENTIALS} when the email or the password does not match a registered
   *     account; the failure never says which field was wrong
   */
  public SignInResponse signIn(SignInRequest body) {
    User user =
        userRepository
            .findByEmailIgnoreCase(body.email().trim())
            .orElseThrow(ErrorCode.INVALID_CREDENTIALS::toException);
    if (!passwordEncoder.matches(body.password(), user.getPasswordHash())) {
      throw ErrorCode.INVALID_CREDENTIALS.toException();
    }

    LocalDateTime now = LocalDateTime.now();
    Session session = new Session();
    session.setToken(newToken());
    session.setUser(user);
    session.setCreatedAt(now);
    session.setLastActiveAt(now);
    session.setExpiresAt(now.plusSeconds(sessionLifetimeSeconds));
    session.setRevoked(false);
    session = sessionRepository.save(session);

    return new SignInResponse(session.getToken());
  }

  private static String newToken() {
    byte[] bytes = new byte[32];
    TOKEN_SOURCE.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
