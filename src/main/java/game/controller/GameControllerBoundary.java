
package game.controller;

import menu.inputData.InitializeGameData;

/**
 * Entry point for controlling the game lifecycle.
 */
public interface GameControllerBoundary {

    /** Initializes the game world without starting the game loop. */
    void initializeGame(InitializeGameData data);

    /**
     * start the game
     */
    void start();

    /**
     * initialize the game with InitializeGameData
     */
    void initializeGame (InitializeGameData data);
}
