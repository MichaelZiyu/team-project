package game.interactor.inputData;

import game.interactor.gameModel.Skin;

/**
 * The local player changes their skin.
 *
 * @param skin the skin to wear from now on
 */
public record SkinCommand(Skin skin) implements CommandType {
}
