package app.auth;

import app.api.ErrorCode;
import app.model.User;
import app.model.UserRepository;
import java.time.LocalDateTime;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Creates accounts: validates the email is free and stores the password only as a secure hash. */
@Service
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  public AuthService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  /**
   * Creates an account for the given email and password.
   *
   * @throws ResponseStatusException with {@link ErrorCode#EMAIL_ALREADY_IN_USE} when the email is
   *     already registered
   */
  public SignUpResponse signUp(SignUpRequest body) {
    String email = body.email().trim();
    if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
      throw ErrorCode.EMAIL_ALREADY_IN_USE.toException();
    }
    User user = new User();
    user.setEmail(email);
    user.setPasswordHash(passwordEncoder.encode(body.password()));
    user.setCreatedAt(LocalDateTime.now());
    user = userRepository.save(user);
    return new SignUpResponse(user.getId(), user.getEmail());
  }
}
