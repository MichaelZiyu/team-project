package game.interactor.inputBoundaries;

import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;

/**
 * handle command input boundary
 */
public interface GameCommandBoundary {

    void handleLocalPlayerCommand(CommandType command);
}
