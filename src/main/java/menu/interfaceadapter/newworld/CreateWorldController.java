package menu.interfaceadapter.newworld;

import menu.usecase.createworld.CreateWorldInputBoundary;
import menu.usecase.createworld.CreateWorldInputData;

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
