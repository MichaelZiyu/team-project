package menu.usecase.saveworld;

/** Output boundary for the Save World use case. */
public interface SaveWorldOutputBoundary {

  /**
   * Presents what happened.
   *
   * @param result the saves there are now, or that it failed
   */
  void present(SaveWorldOutputData result);
}
