package menu.use_case.delete_world;

import menu.use_case.save.SaveId;

/** Input boundary for the Delete World use case. */
public interface DeleteWorldInputBoundary {

  /**
   * Deletes a world's save.
   *
   * @param id the save to delete
   */
  void execute(SaveId id);
}
