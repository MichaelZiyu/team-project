package game.interactor.gameModel.entities;

/** Base extension point for physics updates. The default update is currently empty. */
public abstract class PhysicsBody {

    /** Physics update hook. The base implementation currently performs no work. */
    public void tick() {

    }
}
