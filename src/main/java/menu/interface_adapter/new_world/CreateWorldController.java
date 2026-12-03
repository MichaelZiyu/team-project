package menu.interface_adapter.new_world;

import menu.use_case.create_world.CreateWorldInputBoundary;
import menu.use_case.create_world.CreateWorldInputData;

/** The New World screen's Create World button. */
public final class CreateWorldController {

  private final CreateWorldInputBoundary input;

  /**
   * Creates the controller.
   *
   * @param input the Create World use case
   */
  public CreateWorldController(CreateWorldInputBoundary input) {
    this.input = input;
  }

  /**
   * Makes a world from what was typed.
   *
   * @param name the name as typed
   * @param seed the seed as typed
   */
  public void create(String name, String seed) {
    input.execute(new CreateWorldInputData(name, seed));
  }
}
