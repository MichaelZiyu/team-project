package menu.use_case.create_world;

/** Output boundary for the Create World use case. */
public interface CreateWorldOutputBoundary {

  /**
   * Presents what was decided.
   *
   * @param result the world's name and seed, or why it cannot be made
   */
  void present(CreateWorldOutputData result);
}
