package menu.usecase.createworld;

/** Input boundary for the Create World use case. */
public interface CreateWorldInputBoundary {

  /**
   * Chooses the new world's name and seed from what the player typed.
   *
   * @param input the typed name and seed
   */
  void execute(CreateWorldInputData input);
}
