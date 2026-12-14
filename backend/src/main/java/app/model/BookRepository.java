package app.model;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Reads and writes Book rows; Spring Data implements it. */
public interface BookRepository extends JpaRepository<Book, Long> {

  /** This shelf's books, most recently created first. */
  List<Book> findByShelfOrderByCreatedAtDesc(Shelve shelf);

  /** How many books are currently on this shelf. */
  long countByShelf(Shelve shelf);

  /** A book by id, but only when its shelf belongs to this owner. */
  @Query("select b from Book b where b.id = :id and b.shelf.owner = :owner")
  Optional<Book> findByIdAndOwner(@Param("id") Long id, @Param("owner") User owner);

  /** Delete every book on this shelf, used when the shelf itself is deleted. */
  void deleteByShelf(Shelve shelf);
}
