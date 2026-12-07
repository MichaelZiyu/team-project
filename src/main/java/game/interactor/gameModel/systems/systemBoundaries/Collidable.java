package game.interactor.gamemodel.systems.systemboundaries;

import java.awt.geom.Rectangle2D;

/** A body that takes up room in the world, as the physics system needs to know it. */
public interface Collidable {

  /** Returns the middle of the body's feet: x, then y, in world pixels. */
  double[] getLocation();

  /** Returns the width of the collision box in pixels. */
  int getWidth();

  /** Returns the height of the collision box, up from the feet, in pixels. */
  int getHeight();

  /** Returns whether the body can touch others at all. */
  boolean isCollidable();

  /** Returns how high the body is: on the ground, unless it flies or burrows. */
  default Altitude getAltitude() {
    return Altitude.GROUND;
  }

  /**
   * Returns whether this computer decides what happens to the body.
   * Other players' own computers decide what happens to them.
   */
  boolean isLocal();

  /**
   * Returns whether the body is held to another, such as in its mouth, or holds it: two bodies
   * held together never push each other apart. Either of them may say so.
   */
  default boolean isAttachedTo(Collidable other) {
    return false;
  }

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

  /**
   * Returns the collision box where the body is drawn: raised as high as it is above the lowest
   * ground, in world pixels.
   */
  default Rectangle2D getSeenBox() {
    Rectangle2D box = getBox();
    return new Rectangle2D.Double(
        box.getX(), box.getY() + getElevation(), box.getWidth(), box.getHeight());
  }

  /** Returns how far this body's feet are from another's, in pixels. */
  default double distanceTo(Collidable other) {
    return Math.hypot(
        getLocation()[0] - other.getLocation()[0],
        getLocation()[1] - other.getLocation()[1]);
  }

  /** Returns how much room is between this body's box and another's, in pixels. */
  default double gapTo(Collidable other) {
    Rectangle2D a = getBox();
    Rectangle2D b = other.getBox();
    double across = Math.max(a.getMinX() - b.getMaxX(), b.getMinX() - a.getMaxX());
    double upDown = Math.max(a.getMinY() - b.getMaxY(), b.getMinY() - a.getMaxY());
    return Math.hypot(Math.max(0, across), Math.max(0, upDown));
  }

  /** Returns the way to another body, for a length of 1; or 0 if it is in the same place. */
  default double[] directionTo(Collidable other) {
    double distance = Math.max(distanceTo(other), Double.MIN_NORMAL);
    return new double[] {
        (other.getLocation()[0] - getLocation()[0]) / distance,
        (other.getLocation()[1] - getLocation()[1]) / distance
    };
  }
}
