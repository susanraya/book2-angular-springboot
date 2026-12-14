package app.shelves;

import app.api.ErrorCode;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Lists and creates the signed-in user's shelves. */
@Service
public class ShelveService {

  private final ShelveRepository shelveRepository;
  private final BookRepository bookRepository;

  public ShelveService(ShelveRepository shelveRepository, BookRepository bookRepository) {
    this.shelveRepository = shelveRepository;
    this.bookRepository = bookRepository;
  }

  /** The signed-in user the current request was authenticated as. */
  User currentUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    if (principal instanceof User user) {
      return user;
    }
    throw ErrorCode.SESSION_INVALID.toException();
  }

  /** This user's shelves, most recently created first. */
  public List<ShelveResponse> listShelves(User owner) {
    return shelveRepository.findByOwnerOrderByCreatedAtDesc(owner).stream()
        .map(this::toResponse)
        .toList();
  }

  /**
   * Create a shelf for this user, rejecting an empty/too-long name or one this user already has
   * (case-insensitively).
   */
  public ShelveResponse createShelf(User owner, String name) {
    if (name == null || name.isBlank() || name.length() > 100) {
      throw ErrorCode.VALIDATION_ERROR.toException();
    }
    if (shelveRepository.existsByOwnerAndNameIgnoreCase(owner, name)) {
      throw ErrorCode.SHELF_NAME_TAKEN.toException();
    }
    Shelve shelf = new Shelve();
    shelf.setOwner(owner);
    shelf.setName(name);
    shelf.setCreatedAt(LocalDateTime.now());
    shelf = shelveRepository.save(shelf);
    return toResponse(shelf);
  }

  private ShelveResponse toResponse(Shelve shelf) {
    return new ShelveResponse(
        String.valueOf(shelf.getId()), shelf.getName(), bookRepository.countByShelf(shelf));
  }
}
