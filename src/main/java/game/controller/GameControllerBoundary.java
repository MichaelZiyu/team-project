package game.controller;

import menu.inputData.InitializeGameData;

/**
 * Exposes session initialization and the blocking game loop to application startup code.
 */
public interface GameControllerBoundary {

    /**
     * Runs the blocking simulation loop. Invoke on a worker thread to keep the EDT responsive.
     */
    void run();

    /**
     * initialize the game with InitializeGameData
     */
    void initializeGame (InitializeGameData data);
}
