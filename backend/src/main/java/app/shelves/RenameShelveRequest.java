package app.shelves;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The body of PATCH /api/shelves/{shelfId}.
 *
 * @param name the shelf's new name, 1 to 100 characters, unique (case-insensitively) per owner
 */
public record RenameShelveRequest(@NotBlank @Size(max = 100) String name) {}
