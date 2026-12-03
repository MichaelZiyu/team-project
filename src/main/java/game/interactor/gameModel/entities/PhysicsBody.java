package game.interactor.gameModel.entities;

import game.interactor.gameModel.systems.Collidable;

import java.io.Serializable;

/**
 * A body with a place, a size and a velocity. Subclasses say how big
 * they are ({@link #getWidth}, {@link #getHeight}).
 */
public abstract class PhysicsBody implements Serializable, Collidable {
    private static final long serialVersionUID = 1L;

    private double[] location = new double[]{0.0, 0.0};
    private double[] velocity = new double[]{0.0, 0.0};

    private double velocityCoefficient = 1;

    /** How fast collisions push the body during its next tick. */
    private transient double pushX;
    private transient double pushY;

    /** Not saved: a loaded body can be collided with. */
    private transient boolean outOfReach;

    /**
     * Updates the body's location by its velocity scaled by velocityCoefficient,
     * and by whatever pushed it since the last tick.
     * The coefficient affects displacement without modifying the velocity itself.
     */
    public void tick() {
        for (int i = 0; i < location.length; i++) {
            location[i] += velocity[i] * velocityCoefficient;
        }
        location[0] += pushX;
        location[1] += pushY;
        pushX = 0;
        pushY = 0;
    }

    @Override
    public void push(double x, double y) {
        pushX += x;
        pushY += y;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean isCollidable() {
        return !outOfReach;
    }

    /**
     * Sets whether the body can touch others. It cannot while it is
     * somewhere they are not, such as in a cave.
     */
    public void setCollidable(boolean collidable) {
        outOfReach = !collidable;
        pushX = 0;
        pushY = 0;
    }

    public void setVelocity(double[] velocity) {
        this.velocity = velocity;
    }

    public void setVelocityCoefficient(double coefficient) {
        this.velocityCoefficient = coefficient;
    }

    @Override
    public double[] getLocation() {
        return location;
    }

    /**
     * Moves the body straight to a place, such as where it spawns.
     *
     * @param x the middle of its feet, in world pixels
     * @param y the bottom of its feet, in world pixels
     */
    public void setLocation(double x, double y) {
        location[0] = x;
        location[1] = y;
    }
}
