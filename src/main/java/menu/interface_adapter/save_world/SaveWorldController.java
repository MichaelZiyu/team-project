package menu.interface_adapter.save_world;

import game.interactor.World;
import menu.use_case.save_world.SaveWorldInputBoundary;

/** Saves the world when the player leaves it with Save and Quit. */
public final class SaveWorldController {

  private final SaveWorldInputBoundary input;

  /**
   * Creates the controller.
   *
   * @param input the Save World use case
   */
  public SaveWorldController(SaveWorldInputBoundary input) {
    this.input = input;
  }

  /**
   * Saves a world under its name.
   *
   * @param name the save's name
   * @param world the world, no longer being played
   */
  public void save(String name, World world) {
    input.execute(name, world);
  }
}
