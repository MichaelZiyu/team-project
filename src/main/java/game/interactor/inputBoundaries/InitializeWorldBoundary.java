package game.interactor.inputBoundaries;

import game.data.GamePersistenceBoundary;
import game.data.LoadTextureBoundary;
import menu.inputData.InitializeGameData;

/** Port for initializing a world from menu-provided session data. */
public interface InitializeWorldBoundary {

    /** Initializes world state from the session options supplied by the menu. */
    void initialize(InitializeGameData data);

    void setTextureLoader(LoadTextureBoundary loader);
    void setGameLoader(GamePersistenceBoundary loader);
}
