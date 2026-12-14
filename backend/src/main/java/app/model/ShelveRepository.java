package app.model;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Shelve rows; Spring Data implements it. */
public interface ShelveRepository extends JpaRepository<Shelve, Long> {

  /** This owner's shelves, most recently created first. */
  List<Shelve> findByOwnerOrderByCreatedAtDesc(User owner);

  /** A shelf by id, but only when it belongs to this owner. */
  Optional<Shelve> findByIdAndOwner(Long id, User owner);

  /** Whether this owner already has a shelf with this name (case-insensitive). */
  boolean existsByOwnerAndNameIgnoreCase(User owner, String name);

  /**
   * Whether this owner already has another shelf (not this id) with this name (case-insensitive).
   */
  boolean existsByOwnerAndNameIgnoreCaseAndIdNot(User owner, String name, Long id);
}
