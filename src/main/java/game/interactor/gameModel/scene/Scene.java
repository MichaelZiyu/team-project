package game.interactor.gameModel.scene;

import game.interactor.World;

/** World subsystem advanced by the world once per simulation tick. */
public abstract class Scene {

    /** Advances this subsystem using the owning world as context. */
    public abstract void tick(World world);
}
