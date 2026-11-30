package game.interactor.gameModel.entities;

/** Base extension point for physics updates. The default update is currently empty. */
public abstract class PhysicsBody {

    private double[] location = new double[]{0.0, 0.0};
    private double[] velocity = new double[]{0.0, 0.0};

    private double velocityCoefficient = 1;

    /**
     * Updates the body's location by its velocity scaled by velocityCoefficient.
     * The coefficient affects displacement without modifying the velocity itself.
     */
    public void tick() {
        for (int i = 0; i < location.length; i++) {
            location[i] += velocity[i] * velocityCoefficient;
        }
    }

    public void setVelocity(double[] velocity) {
        this.velocity = velocity;
    }

    public void setVelocityCoefficient(double coefficient) {
        this.velocityCoefficient = coefficient;
    }

    public double[] getLocation() {
        return location;
    }
}
