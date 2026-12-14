package app.shelves;

/**
 * A shelf as returned by the shelves endpoints.
 *
 * @param id the shelf's identifier
 * @param name the shelf's name
 * @param bookCount how many books currently sit on this shelf
 */
public record ShelveResponse(String id, String name, long bookCount) {}
