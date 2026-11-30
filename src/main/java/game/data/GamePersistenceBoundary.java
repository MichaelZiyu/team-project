package game.data;

import game.interactor.World;

/** Persistence port for reconstructing a world from a named save. */
public interface GamePersistenceBoundary {

    /** Loads the save identified by filename. Implementations define the save format and failure behavior. */
    World loadGame(String filename);
}
