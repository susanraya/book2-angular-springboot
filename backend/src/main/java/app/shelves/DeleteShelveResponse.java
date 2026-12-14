package app.shelves;

/**
 * The body returned by DELETE /api/shelves/{shelfId} on success.
 *
 * @param id the id of the shelf that was deleted
 */
public record DeleteShelveResponse(String id) {}
