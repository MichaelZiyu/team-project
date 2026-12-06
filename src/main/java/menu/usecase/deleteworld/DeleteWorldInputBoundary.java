package menu.usecase.deleteworld;

import menu.usecase.save.SaveId;

/** Input boundary for the Delete World use case. */
public interface DeleteWorldInputBoundary {

  /**
   * Deletes a world's save.
   *
   * @param id the save to delete
   */
  void execute(SaveId id);
}
