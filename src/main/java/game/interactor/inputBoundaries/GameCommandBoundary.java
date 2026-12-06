package game.interactor.inputboundaries;

import game.interactor.inputdata.CommandType;

/**
 * Handle command input boundary.
 */
public interface GameCommandBoundary {

  /** Applies a translated command for the locally controlled player. */
  void handlePlayerCommand(CommandType command);
}
