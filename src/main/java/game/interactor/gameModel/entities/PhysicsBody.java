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
 * walks off one. One that {@link #entersWater does not go into water} cannot move onto it either,
 * however it is moved: one already in water can move only out of it. A body that flies ({@link
 * #getHoverHeight}) keeps that high above the ground under it instead, over any terrace or water.
 *
 * <p>How fast it moves of itself is also scaled by its {@link #setStatusSpeedCoefficient statuses'
 * coefficient}; being pushed or knocked back is not.
 */
public abstract class PhysicsBody implements Serializable, Collidable {
    private static final long serialVersionUID = 1L;

    /** How much of the rest of a knockback happens each tick. */
    private static final double KNOCKBACK_SHARE = 0.2;

    /** How fast a flying body rises or sinks to its height over the ground, in pixels per tick. */
    private static final double HOVER_SPEED = 3;

    private double[] location = new double[]{0.0, 0.0};
    private double[] velocity = new double[]{0.0, 0.0};

    private double velocityCoefficient = 1;

    /** How many times as fast as usual its statuses make it move of itself. */
    private transient double statusSpeedCoefficient = 1;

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

    /** Whether it has bounced off something in the air since it last stood on the ground. */
    private transient boolean bounced;

    /**
     * Updates the body's location by its velocity scaled by velocityCoefficient,
     * and by whatever pushed it since the last tick or knocked it back.
     * The coefficient affects displacement without modifying the velocity itself.
     * Each way it moves is refused if it would put its feet on ground higher than they are;
     * then it rises or falls onto the ground under it.
     */
    public void tick() {
        liftOntoGround();
        double speed = velocityCoefficient * statusSpeedCoefficient;
        double dx = velocity[0] * speed + pushX + knockbackX * KNOCKBACK_SHARE;
        double dy = velocity[1] * speed + pushY + knockbackY * KNOCKBACK_SHARE;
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
        if (isFlying()) {
            double height = groundPx(location[0], location[1]) + getHoverHeight();
            elevation += Math.max(-HOVER_SPEED, Math.min(HOVER_SPEED, height - elevation));
            verticalSpeed = 0;
            return;
        }
        if (liftOntoGround()) {
            return;
        }
        double floor = groundPx(location[0], location[1]);
        if (isHeldInAir() && elevation > floor) {
            verticalSpeed = 0; // It falls from where it was let go.
            return;
        }
        if (elevation == floor && verticalSpeed == 0) {
            bounced = false;
            return; // Standing on it.
        }
        verticalSpeed -= GameSettings.GRAVITY;
        elevation += verticalSpeed;
        if (elevation <= floor) {
            elevation = floor;
            verticalSpeed = 0;
            bounced = false;
        }
    }

    /**
     * Puts a body that is below the ground under it, as after spawning or loading, on top of it.
     *
     * @return whether it was below the ground
     */
    private boolean liftOntoGround() {
        if (ignoresGround() || isFlying()) {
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
        if (!ignoresGround() && !isFlying() && isOnGround()) {
            verticalSpeed = GameSettings.JUMP_SPEED;
        }
    }

    /**
     * Throws the body, in the air, up again, as off something it hits: to a height over the ground
     * under it, so that it can land on ground that high. On the ground, or flying, it does not.
     *
     * @param height how high over the ground under it it rises, in pixels
     */
    public void bounce(double height) {
        if (ignoresGround() || isFlying() || isOnGround()) {
            return;
        }
        double rise = groundPx(location[0], location[1]) + height - elevation;
        if (rise > 0) {
            // The half tick of gravity makes up for moving in whole ticks, as a jump's does.
            verticalSpeed = Math.sqrt(2 * GameSettings.GRAVITY * rise) + GameSettings.GRAVITY / 2;
            bounced = true;
        }
    }

    /**
     * Throws the body up from where it is, on the ground or in the air, as high again as asked.
     * Unlike a {@link #bounce}, it does not count as bounced. A flying body does not.
     *
     * @param height how high above where it is it rises, in pixels
     */
    public void leap(double height) {
        if (ignoresGround() || isFlying() || height <= 0) {
            return;
        }
        // The half tick of gravity makes up for moving in whole ticks, as a jump's does.
        verticalSpeed = Math.sqrt(2 * GameSettings.GRAVITY * height) + GameSettings.GRAVITY / 2;
    }

    /** Returns whether something keeps the body where it is in the air, instead of falling. */
    protected boolean isHeldInAir() {
        return false;
    }

    /** Returns whether the body is in the air from a bounce, until it lands. */
    public boolean isBouncing() {
        return bounced;
    }

    /**
     * Returns whether the body stands on the ground, neither jumping, falling nor flying. One
     * below the ground, as just after spawning or loading, stands on it: it is put on top of it.
     */
    public boolean isOnGround() {
        return ignoresGround()
                || !isFlying()
                && verticalSpeed == 0 && elevation <= groundPx(location[0], location[1]);
    }

    /**
     * Returns how high above the ground under it the body flies, in pixels; 0 for a body that
     * walks on it.
     */
    protected double getHoverHeight() {
        return 0;
    }

    /** Returns whether the body flies, above the ground and any terrace. */
    public final boolean isFlying() {
        return getHoverHeight() > 0;
    }

    /**
     * Returns how many times harder than others the body is to push or knock back: 1 for most.
     */
    protected double getHeaviness() {
        return 1;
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
        if (ignoresGround() || isFlying()) {
            return false;
        }
        double floor = groundPx(x, y);
        return floor > elevation + 1e-9 && floor <= elevation + Ground.STEP_PX;
    }

    /** Returns whether the body goes into water. Most do; it is a wall to one that does not. */
    protected boolean entersWater() {
        return true;
    }

    /** Returns whether the body stands in water, not flying over it. */
    public boolean isInWater() {
        return !ignoresGround() && !isFlying()
                && ground.isWater(Ground.tileAt(location[0]), Ground.tileAt(location[1]));
    }

    /**
     * Sets how many times as fast as usual its statuses make the body move of itself.
     *
     * @param coefficient 1 for its usual speed
     */
    public void setStatusSpeedCoefficient(double coefficient) {
        statusSpeedCoefficient = coefficient;
    }

    /** Returns how many times as fast as usual its statuses make the body move of itself. */
    public double getStatusSpeedCoefficient() {
        return statusSpeedCoefficient;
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
        return ignoresGround() || isFlying()
                || groundPx(x, y) <= elevation + 1e-9 && (entersWater() || !isWaterUnder(x, y));
    }

    /**
     * Returns how high the ground is under the body's feet, at its highest: the feet are as wide
     * as the body, so it is stopped by a terrace at its side, not halfway in, and stands on a
     * terrace while any part of it is over one.
     */

    private double groundPx(double x, double y) {
        int row = Ground.tileAt(y);
        int highest = Integer.MIN_VALUE;
        for (int column = firstColumnUnder(x); column <= lastColumnUnder(x); column++) {
            highest = Math.max(highest, ground.heightAt(column, row));
        }
        return highest * (double) Ground.STEP_PX;
    }

    /** Returns whether any tile under the body's feet, were it there, is water. */
    private boolean isWaterUnder(double x, double y) {
        int row = Ground.tileAt(y);
        for (int column = firstColumnUnder(x); column <= lastColumnUnder(x); column++) {
            if (ground.isWater(column, row)) {
                return true;
            }
        }
        return false;
    }

    private int firstColumnUnder(double x) {
        return Ground.tileAt(x - getWidth() / 2.0);
    }

    private int lastColumnUnder(double x) {
        return Ground.tileAt(Math.nextDown(x + getWidth() / 2.0));
    }

    @Override
    public void knockBack(double x, double y) {
        knockbackX = x / getHeaviness();
        knockbackY = y / getHeaviness();
    }

    @Override
    public void push(double x, double y) {
        pushX += x / getHeaviness();
        pushY += y / getHeaviness();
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
