package game.interactor.inputBoundaries;

import menu.inputData.InitializeGameData;

/** Port for initializing a world from menu-provided session data. */
public interface InitializeWorldBoundary {

    /** Initializes world state from the session options supplied by the menu. */
    void initialize(InitializeGameData data);
}
