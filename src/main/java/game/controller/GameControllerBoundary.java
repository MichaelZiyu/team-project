
package game.controller;

import common.InitializeGameData;
import game.interactor.gamemodel.Skin;
import game.serveraccess.MultiplayerSession;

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
   * Asks for the player to travel to a lit save point, at the loop's next command step, even
   * while the game is paused. Safe to call from any thread.
   *
   * @param arrivalX where they stand there, across, in world pixels
   * @param arrivalY where they stand there, up, in world pixels
   */
  void requestTravel(double arrivalX, double arrivalY);

  /**
   * Asks for the player to wear a skin, from the loop's next command step on, even while
   * the game is paused. Safe to call from any thread.
   */
  void requestSkin(Skin skin);

  /**
   * Stops the world where it is, or lets it go on. A world shared with others goes on anyway,
   * for as long as it is shared. Safe to call from any thread.
   */
  void setPaused(boolean paused);

  /**
   * Shares this game through a multiplayer session from now on, or stops
   * sharing it. Called from the menus, at any time during the game.
   *
   * @param session the session, or null to stop
   * @param host true if this game hosts the world: it then sets the
   *             world's time, weather and lightning for its visitors
   */
  void setMultiplayer(MultiplayerSession session, boolean host);
}
