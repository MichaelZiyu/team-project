package menu.use_case.delete_world;

/** Output boundary for the Delete World use case. */
public interface DeleteWorldOutputBoundary {

  /**
   * Presents what happened.
   *
   * @param result the saves left, or that it failed
   */
  void present(DeleteWorldOutputData result);
}
