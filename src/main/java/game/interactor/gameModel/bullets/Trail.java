package game.interactor.gamemodel.bullets;

import game.interactor.gamemodel.Texture;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The laser a kind of bullet leaves along where it flew each tick, which fades: one animation,
 * drawn along the picture's width, turned to the way the bullet flew. The ways it was last turned
 * to are kept, as a bullet mostly flies on one way.
 */
public final class Trail {

  /** How many ways turned are kept. */
  private static final int KEPT = 24;

  private final Texture along;

  /** The animation turned to each way kept, by whole degrees, the least recently used first. */
  private final Map<Integer, Texture> turned = new LinkedHashMap<>(KEPT, 0.75f, true) {
    /** The id saves were written with before this class's package was renamed. */
    private static final long serialVersionUID = 2044037629563704783L;

    @Override
    protected boolean removeEldestEntry(Map.Entry<Integer, Texture> eldest) {
      return size() > KEPT;
    }
  };

  /** Creates a trail from its animation drawn along the picture's width. */
  public Trail(Texture along) {
    this.along = along;
  }

  /**
   * Returns the trail left going from one place to another, played from its start.
   *
   * @param from where it went from, in world pixels, whose y runs up
   * @param to where it went to, in world pixels
   */
  public Texture between(double[] from, double[] to) {
    int degrees = (int) Math.round(Math.toDegrees(Math.atan2(to[1] - from[1], to[0] - from[0])));
    // A trail looks the same either way along, so half a turn of ways is enough.
    int way = Math.floorMod(degrees, 180);
    return turned.computeIfAbsent(way, w -> along.rotated(Math.toRadians(w))).copy();
  }
}
