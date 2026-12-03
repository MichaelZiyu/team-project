package menu.use_case.save_world;

import game.interactor.World;

/** Input boundary for the Save World use case. */
public interface SaveWorldInputBoundary {

  /**
   * Saves a world under its name, replacing any save of that name.
   *
   * @param name the save's name
   * @param world the world, no longer being played
   */
  void execute(String name, World world);
}
