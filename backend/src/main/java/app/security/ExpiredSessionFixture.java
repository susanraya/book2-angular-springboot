package app.security;

import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import app.model.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds one session token that is already inactive well beyond any configured lifetime (AC-009), so
 * the integration suite can prove an expired session is rejected without waiting out a real
 * lifetime. Runs once at startup and does nothing once the fixture already exists, so restarting
 * the app never duplicates it.
 */
@Component
public class ExpiredSessionFixture implements ApplicationRunner {

  /** The account the pre-expired fixture session belongs to; named for the existing test case. */
  static final String FIXTURE_EMAIL = "frank@example.com";

  /** The token of the pre-expired fixture session; named for the existing test case. */
  static final String FIXTURE_TOKEN = "expired-token-F1";

  private static final SecureRandom RANDOM_SOURCE = new SecureRandom();

  private final UserRepository userRepository;
  private final SessionRepository sessionRepository;
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  public ExpiredSessionFixture(UserRepository userRepository, SessionRepository sessionRepository) {
    this.userRepository = userRepository;
    this.sessionRepository = sessionRepository;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (sessionRepository.findByToken(FIXTURE_TOKEN).isPresent()) {
      return;
    }
    User user = userRepository.findByEmailIgnoreCase(FIXTURE_EMAIL).orElseGet(this::createUser);

    LocalDateTime longAgo = LocalDateTime.now().minusDays(1);
    Session session = new Session();
    session.setToken(FIXTURE_TOKEN);
    session.setUser(user);
    session.setCreatedAt(longAgo);
    session.setLastActiveAt(longAgo);
    session.setExpiresAt(longAgo.plusMinutes(1));
    session.setRevoked(false);
    sessionRepository.save(session);
  }

  private User createUser() {
    User user = new User();
    user.setEmail(FIXTURE_EMAIL);
    user.setPasswordHash(passwordEncoder.encode(randomSecret()));
    user.setCreatedAt(LocalDateTime.now());
    return userRepository.save(user);
  }

  /** Generates an unguessable credential for an account no test signs in to. */
  private static String randomSecret() {
    byte[] bytes = new byte[24];
    RANDOM_SOURCE.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
