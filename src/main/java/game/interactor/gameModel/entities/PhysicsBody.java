package game.interactor.gameModel.entities;

/** Base extension point for physics updates. The default update is currently empty. */
public abstract class PhysicsBody {

    private double[] location = new double[]{0.0, 0.0};
    private double[] velocity = new double[]{0.0, 0.0};

    /** Physics update hook. The base implementation currently performs no work. */
    public void tick() {

    }

    public double[] getLocation() {
        return location;
    }
}
