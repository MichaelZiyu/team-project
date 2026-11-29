package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.Texture;

/** Movement animation state. A texture must be assigned before ticking. */
public abstract class MovementState {

    Texture texture;

    /** Advances the assigned texture animation. Requires a non-null texture. */
    public void tick() {
        texture.tick();
    }
}
