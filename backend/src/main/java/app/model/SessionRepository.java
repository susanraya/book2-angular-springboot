package app.model;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Session rows; Spring Data implements it. */
public interface SessionRepository extends JpaRepository<Session, Long> {

  Optional<Session> findByToken(String token);
}
