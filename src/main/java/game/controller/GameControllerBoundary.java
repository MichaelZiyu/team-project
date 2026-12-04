
package game.controller;

import menu.inputData.InitializeGameData;

/**
 * Entry point for controlling the game lifecycle.
 */
public interface GameControllerBoundary {

    /** Initializes the game world without starting the game loop. */
    void initializeGame(InitializeGameData data);

    /** Starts the game loop on a dedicated thread. */
    void start();

    /** Runs the game loop on the calling thread. */
    void run();

    /**
     * Asks the game loop to end: the world is told to exit at the loop's next
     * command step. Safe to call from any thread.
     */
    void requestExit();

    /**
     * Asks for the dead player to come back to life, at the loop's next
     * command step. Safe to call from any thread.
     */
    void requestRespawn();

    /**
     * Stops the world where it is, or lets it go on. A world shared with others goes on anyway,
     * for as long as it is shared. Safe to call from any thread.
     */
    void setPaused(boolean paused);
}
