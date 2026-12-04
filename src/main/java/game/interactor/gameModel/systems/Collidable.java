package game.interactor.gameModel.systems;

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
}
