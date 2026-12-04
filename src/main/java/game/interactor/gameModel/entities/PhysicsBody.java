package game.interactor.gameModel.entities;

import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.gameModel.weather.Ground;
import game.settings.GameSettings;

import java.io.Serializable;

/**
 * A body with a place, a size and a velocity. Subclasses say how big
 * they are ({@link #getWidth}, {@link #getHeight}).
 *
 * <p>It stands on a {@link Ground}: its feet are as high as the terrace under them. It cannot walk
 * onto ground higher than its feet, so it climbs a terrace only by jumping, and it falls when it
 * walks off one.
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

    /** The ground it stands on; null for level ground. Given again after a load. */
    private transient Ground ground;

    /** How high its feet are above the lowest ground, in pixels. */
    private transient double elevation;

    /** How fast it rises (or falls, when negative), in pixels per tick. */
    private transient double verticalSpeed;

    /**
     * Updates the body's location by its velocity scaled by velocityCoefficient,
     * and by whatever pushed it since the last tick or knocked it back.
     * The coefficient affects displacement without modifying the velocity itself.
     * Each way it moves is refused if it would put its feet on ground higher than they are;
     * then it rises or falls onto the ground under it.
     */
    public void tick() {
        liftOntoGround();
        double dx = velocity[0] * velocityCoefficient + pushX + knockbackX * KNOCKBACK_SHARE;
        double dy = velocity[1] * velocityCoefficient + pushY + knockbackY * KNOCKBACK_SHARE;
        if (canStandAt(location[0] + dx, location[1])) {
            location[0] += dx;
        }
        if (canStandAt(location[0], location[1] + dy)) {
            location[1] += dy;
        }
        pushX = 0;
        pushY = 0;
        knockbackX *= 1 - KNOCKBACK_SHARE;
        knockbackY *= 1 - KNOCKBACK_SHARE;
        settle();
    }

    /**
     * Rises or falls one tick towards the ground under the body, without moving it across: for
     * bodies moved straight to their places. A body below the ground, as after spawning or
     * loading, is lifted onto it at once.
     */
    protected void settle() {
        if (ignoresGround()) {
            elevation = 0;
            verticalSpeed = 0;
            return;
        }
        if (liftOntoGround()) {
            return;
        }
        double floor = groundPx(location[0], location[1]);
        if (elevation == floor && verticalSpeed == 0) {
            return; // Standing on it.
        }
        verticalSpeed -= GameSettings.GRAVITY;
        elevation += verticalSpeed;
        if (elevation <= floor) {
            elevation = floor;
            verticalSpeed = 0;
        }
    }

    /**
     * Puts a body that is below the ground under it, as after spawning or loading, on top of it.
     *
     * @return whether it was below the ground
     */
    private boolean liftOntoGround() {
        if (ignoresGround()) {
            return false;
        }
        double floor = groundPx(location[0], location[1]);
        if (elevation < floor) {
            elevation = floor;
            verticalSpeed = 0;
            return true;
        }
        return false;
    }

    /** Jumps, if standing on the ground: high enough to climb one terrace, not two. */
    public void jump() {
        launch();
    }

    @Override
    public void launch() {
        if (!ignoresGround() && isOnGround()) {
            verticalSpeed = GameSettings.JUMP_SPEED;
        }
    }

    /** Returns whether the body stands on the ground, neither jumping nor falling. */
    public boolean isOnGround() {
        return ignoresGround()
                || verticalSpeed == 0 && elevation == groundPx(location[0], location[1]);
    }

    /** Returns how high the ground under the body is above the lowest ground, in pixels. */
    public double getGroundElevation() {
        return ignoresGround() ? 0 : groundPx(location[0], location[1]);
    }

    /**
     * Returns whether the body is stopped from walking on by a terrace that a jump would climb:
     * one level higher, not more.
     */
    protected boolean isBlockedByTerrace() {
        double dx = velocity[0] * velocityCoefficient;
        double dy = velocity[1] * velocityCoefficient;
        return isOnGround()
                && (isTerrace(location[0] + dx, location[1])
                || isTerrace(location[0], location[1] + dy));
    }

    /** Returns whether a place is too high to walk onto, but not to jump onto. */
    private boolean isTerrace(double x, double y) {
        return !canStandAt(x, y) && groundPx(x, y) <= elevation + Ground.STEP_PX;
    }

    /**
     * Sets the ground the body stands on.
     *
     * @param ground the ground, or null for level ground
     */
    public void setGround(Ground ground) {
        this.ground = ground;
    }

    @Override
    public double getElevation() {
        return elevation;
    }

    /**
     * Puts the body's feet at a height, though never under the ground: for bodies that another
     * computer says are in the air.
     */
    protected void setElevation(double elevation) {
        this.elevation = ignoresGround()
                ? 0
                : Math.max(elevation, groundPx(location[0], location[1]));
        verticalSpeed = 0;
    }

    /** In a cave, or with no ground, everything is level. */
    private boolean ignoresGround() {
        return ground == null || outOfReach;
    }

    private boolean canStandAt(double x, double y) {
        return ignoresGround() || groundPx(x, y) <= elevation + 1e-9;
    }

    /**
     * Returns how high the ground is under the body's feet, at its highest: the feet are as wide
     * as the body, so it is stopped by a terrace at its side, not halfway in, and stands on a
     * terrace while any part of it is over one.
     */

    private double groundPx(double x, double y) {
        double half = getWidth() / 2.0;
        int row = Ground.tileAt(y);
        int last = Ground.tileAt(Math.nextDown(x + half));
        int highest = Integer.MIN_VALUE;
        for (int column = Ground.tileAt(x - half); column <= last; column++) {
            highest = Math.max(highest, ground.heightAt(column, row));
        }
        return highest * (double) Ground.STEP_PX;
    }

    @Override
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
