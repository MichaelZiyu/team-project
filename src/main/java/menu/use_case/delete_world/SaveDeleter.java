package menu.use_case.delete_world;

import menu.use_case.save.SaveId;

/** Data access interface owned by the Delete World use case: removes a save for good. */
public interface SaveDeleter {

  /**
   * Deletes a save.
   *
   * @param id the save to delete
   * @throws DeleteFailure if it is not there or could not be deleted
   */
  void delete(SaveId id) throws DeleteFailure;

  /** A save could not be deleted. */
  final class DeleteFailure extends Exception {
    /**
     * Creates the failure.
     *
     * @param cause why
     */
    public DeleteFailure(Throwable cause) {
      super(cause);
    }
  }
}
