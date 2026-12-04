package menu.interface_adapter.delete_world;

import menu.use_case.delete_world.DeleteWorldInputBoundary;
import menu.use_case.save.SaveId;

/** The Load World screen's Delete World button, once confirmed. */
public final class DeleteWorldController {

  private final DeleteWorldInputBoundary input;

  /**
   * Creates the controller.
   *
   * @param input the Delete World use case
   */
  public DeleteWorldController(DeleteWorldInputBoundary input) {
    this.input = input;
  }

  /**
   * Deletes a world's save.
   *
   * @param selectionKey the save's key, as the list gives it
   */
  public void delete(String selectionKey) {
    input.execute(new SaveId(selectionKey));
  }
}
