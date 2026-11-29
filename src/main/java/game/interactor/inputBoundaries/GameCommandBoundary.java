package game.interactor.inputBoundaries;

import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;

/**
 * handle command input boundary
 */
public interface GameCommandBoundary {

    /** Applies a translated command for the locally controlled player. */
    void handleLocalPlayerCommand(CommandType command);
}
