package app.shelves;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The body of POST /api/shelves.
 *
 * @param name the shelf's name, 1 to 100 characters, unique (case-insensitively) per owner
 */
public record CreateShelveRequest(@NotBlank @Size(max = 100) String name) {}
