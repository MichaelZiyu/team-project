package game.data;

import game.interactor.World;
import java.io.Serializable;

/** Persistence port for reconstructing a world from a named save. */
public interface GamePersistenceBoundary extends Serializable {

  /**
   * Loads the save identified by filename. Implementations define the save format and failure
   * behavior.
   */
  World loadGame(String filename);

  /**
   * Saves a world under a name, replacing any save with that name.
   *
   * @param filename the save name
   * @param world the world to save
   */
  void saveGame(String filename, World world);
}
