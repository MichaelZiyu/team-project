package game.interactor.gamemodel.systems.systemboundaries;

import java.io.Serializable;

/**
 * A spot in the world, such as where someone comes back to life at a save point.
 *
 * @param x across, in world pixels
 * @param y up, in world pixels
 */
public record WorldSpot(double x, double y) implements Serializable {
  private static final long serialVersionUID = 1L;
}
