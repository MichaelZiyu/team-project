package game.gameOutput;

import game.interactor.gameModel.Texture;
import java.util.List;

/**
 * Shows and sounds the game, as the renderer works it out: where each image goes on the screen,
 * and what should be heard.
 */
public interface GameViewBoundary {

    void updateScreen(RenderableData data);
}
