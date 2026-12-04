package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;

/**
 * Another player in a multiplayer game, moved by the positions the server sends rather than by
 * this computer's keyboard.
 *
 * <p>Positions can arrive a little unevenly, so the player glides towards the latest one instead
 * of jumping, and shows the animation its own computer reports ({@link #show}).
 */
public class RemotePlayer extends Player {

  private static final long serialVersionUID = 1L;

  /**
   * How far behind the latest position the player may fall before it jumps there instead of
   * gliding, in pixels: ten blocks.
   */
  static final double SNAP_DISTANCE_PX = 640;

  /**
   * How much of the remaining distance the player covers each tick when it has fallen far
   * behind, so it catches up quickly.
   */
  static final double CATCH_UP_SHARE = 0.15;

  /** How close counts as being there, in pixels. */
  static final double ARRIVED_PX = 0.5;

  /** Where the server last said the player is; null until it first says. */
  private double[] target;

  /**
   * Creates another player.
   *
   * @param id the player's ID, as the server knows it
   * @param textureLoader loads the player's images
   */
  public RemotePlayer(String id, LoadTextureBoundary textureLoader) {
    super(id, textureLoader);
  }

  @Override
  public boolean isLocal() {
    return false;
  }

  /**
   * Tells the player where it is now, according to the server. The first time, it appears there
   * at once; after that, it glides there.
   *
   * @param x the middle of its feet, in world pixels
   * @param y the bottom of its feet, in world pixels
   */
  public void moveTo(double x, double y) {
    if (target == null) {
      setLocation(x, y);
    }
    target = new double[] {x, y};
  }

  /**
   * Glides towards the latest position at running speed or faster, and moves its animation on.
   */
  @Override
  public void tick() {
    if (target != null) {
      double[] at = getLocation();
      double dx = target[0] - at[0];
      double dy = target[1] - at[1];
      double distance = Math.hypot(dx, dy);
      double step =
          Math.max(
              stats.getWalkingSpeed() * stats.getRunCoefficient(),
              distance * CATCH_UP_SHARE);
      if (distance > SNAP_DISTANCE_PX || distance <= step) {
        setLocation(target[0], target[1]);
      } else {
        setLocation(at[0] + dx / distance * step, at[1] + dy / distance * step);
      }
    }
    // Their own computer moves them across; here they stand on the ground under them.
    settle();
    stateManager.tick();
  }

  /**
   * Shows the animation the player's own computer reports, such as walking left or standing.
   *
   * @param animation the animation's folder name, such as "moveleft"
   */
  public void show(String animation) {
    if (!animation.equals(stateManager.getAnimationName())) {
      stateManager.setState(animation);
    }
  }

}
