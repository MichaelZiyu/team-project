package game.interactor.inputBoundaries;

import game.interactor.inputData.CommandType;

/**
 * handle command input boundary
 */
public interface GameCommandBoundary {

    /** Applies a translated command for the locally controlled player. */
    void handlePlayerCommand(CommandType command);
}
