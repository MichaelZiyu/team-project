package game.interactor.inputdata;

import game.interactor.gamemodel.Skin;

/**
 * The local player changes their skin.
 *
 * @param skin the skin to wear from now on
 */
public record SkinCommand(Skin skin) implements CommandType {
}
