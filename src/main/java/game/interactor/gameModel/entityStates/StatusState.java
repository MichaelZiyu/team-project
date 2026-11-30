package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.Texture;

import java.io.Serializable;

/** Concurrent status-effect animation state. A texture must be assigned before ticking. */
public abstract class StatusState implements Serializable {

    Texture texture;

    /** Advances the assigned effect texture. Requires a non-null texture. */
    public void tick() {
        texture.tick();
    }
}
