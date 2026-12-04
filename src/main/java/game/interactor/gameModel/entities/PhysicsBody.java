package game.interactor.gameModel.entities;

import game.interactor.gameModel.systems.Collidable;

import java.io.Serializable;

/**
 * A body with a place, a size and a velocity. Subclasses say how big
 * they are ({@link #getWidth}, {@link #getHeight}).
 */
public abstract class PhysicsBody implements Serializable, Collidable {
    private static final long serialVersionUID = 1L;

    /** How much of the rest of a knockback happens each tick. */
    private static final double KNOCKBACK_SHARE = 0.2;

    private double[] location = new double[]{0.0, 0.0};
    private double[] velocity = new double[]{0.0, 0.0};

    private double velocityCoefficient = 1;

    /** How fast collisions push the body during its next tick. */
    private transient double pushX;
    private transient double pushY;

    /** How much of a knockback is still to come, in pixels. */
    private transient double knockbackX;
    private transient double knockbackY;

    /** Not saved: a loaded body can be collided with. */
    private transient boolean outOfReach;

    /**
     * Updates the body's location by its velocity scaled by velocityCoefficient,
     * and by whatever pushed it since the last tick or knocked it back.
     * The coefficient affects displacement without modifying the velocity itself.
     */
    public void tick() {
        for (int i = 0; i < location.length; i++) {
            location[i] += velocity[i] * velocityCoefficient;
        }
        location[0] += pushX + knockbackX * KNOCKBACK_SHARE;
        location[1] += pushY + knockbackY * KNOCKBACK_SHARE;
        pushX = 0;
        pushY = 0;
        knockbackX *= 1 - KNOCKBACK_SHARE;
        knockbackY *= 1 - KNOCKBACK_SHARE;
    }

    /**
     * Knocks the body away, quickly at first, then slowing down.
     *
     * @param x how far to the right, in pixels
     * @param y how far up, in pixels
     */
    public void knockBack(double x, double y) {
        knockbackX = x;
        knockbackY = y;
    }

    @Override
    public void push(double x, double y) {
        pushX += x;
        pushY += y;
    }

    @Override
    public boolean isLocal() {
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
        knockBack(0, 0);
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
