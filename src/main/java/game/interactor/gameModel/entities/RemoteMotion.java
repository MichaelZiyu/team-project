package game.interactor.gameModel.entities;

import game.interactor.gameModel.core.PhysicsBody;

/**
 * Moves a body to where another computer says it is.
 *
 * <p>Positions can arrive a little unevenly, so the body glides towards the latest one instead of
 * jumping.
 */
final class RemoteMotion {

  /**
   * How far behind the latest position the body may fall before it jumps there instead of
   * gliding, in pixels: ten blocks.
   */
  static final double SNAP_DISTANCE_PX = 640;

  /**
   * How much of the remaining distance the body covers each tick when it has fallen far behind,
   * so it catches up quickly.
   */
  private static final double CATCH_UP_SHARE = 0.15;

  private double targetX;
  private double targetY;

  void setTarget(double x, double y) {
    targetX = x;
    targetY = y;
  }

  /** Moves the body for one tick, at a speed in pixels per tick, or faster to catch up. */
  void move(PhysicsBody body, double speed) {
    double[] at = body.getLocation();
    double dx = targetX - at[0];
    double dy = targetY - at[1];
    double distance = Math.hypot(dx, dy);
    double step = Math.max(speed, distance * CATCH_UP_SHARE);
    if (distance > SNAP_DISTANCE_PX || distance <= step) {
      body.setLocation(targetX, targetY);
    } else {
      body.setLocation(at[0] + dx / distance * step, at[1] + dy / distance * step);
    }
  }
}
