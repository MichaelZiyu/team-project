package menu.usecase.deleteworld;

/** Output boundary for the Delete World use case. */
public interface DeleteWorldOutputBoundary {

  /**
   * Presents what happened.
   *
   * @param result the saves left, or that it failed
   */
  void present(DeleteWorldOutputData result);
}
