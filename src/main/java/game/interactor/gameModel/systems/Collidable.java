package game.interactor.gameModel.systems;

import java.awt.geom.Rectangle2D;

/** A body that takes up room in the world, as {@link PhysicsSystem} needs to know it. */
public interface Collidable {

    /** Returns the middle of the body's feet: x, then y, in world pixels. */
    double[] getLocation();

    /** Returns the width of the collision box in pixels. */
    int getWidth();

    /** Returns the height of the collision box, up from the feet, in pixels. */
    int getHeight();

    /** Returns whether the body can touch others at all. */
    boolean isCollidable();

    /**
     * Returns whether this computer decides what happens to the body.
     * Other players' own computers decide what happens to them.
     */
    boolean isLocal();

    /**
     * Adds to the speed the body is pushed at during its next tick.
     *
     * @param x the speed to the right, in pixels per tick
     * @param y the speed up, in pixels per tick
     */
    void push(double x, double y);

    /**
     * Knocks the body away, quickly at first, then slowing down.
     *
     * @param x how far to the right, in pixels
     * @param y how far up, in pixels
     */
    void knockBack(double x, double y);

    /** Throws the body into the air, as high as a jump, if it stands on the ground. */
    void launch();

    /** Returns how high the body's feet are above the lowest ground, in pixels. */
    double getElevation();

    /** Returns the collision box, in world pixels. */
    default Rectangle2D getBox() {
        double[] feet = getLocation();
        return new Rectangle2D.Double(
                feet[0] - getWidth() / 2.0, feet[1], getWidth(), getHeight());
    }

    /** Returns how far this body's feet are from another's, in pixels. */
    default double distanceTo(Collidable other) {
        return Math.hypot(
                getLocation()[0] - other.getLocation()[0],
                getLocation()[1] - other.getLocation()[1]);
    }
}
