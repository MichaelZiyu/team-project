package game.interactor.gamemodel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Effect;
import game.interactor.gamemodel.EightWays;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import java.awt.geom.Rectangle2D;

/** A slash seen each of eight ways, as big as the fan it reaches, round its user's middle. */
final class SlashLooks {

  /** The slash each way, in the order of {@link EightWays#NAMES}. */
  private final Texture[] ways = new Texture[EightWays.NAMES.size()];

  /**
   * Loads the slash, from folders named "slash" and then the way.
   *
   * @param folder the folder the slashes' folders are in
   * @param reach how far the fan reaches, in pixels
   */
  void load(LoadTextureBoundary loader, String folder, int reach) {
    for (int i = 0; i < ways.length; i++) {
      ways[i] = loader.loadTexture(
          folder + "/slash" + EightWays.NAMES.get(i), 2 * reach, 2 * reach);
    }
  }

  /** Shows the slash the nearest of the eight ways to a way, round a user's middle. */
  void show(Collidable user, double[] way) {
    Texture slash = ways[EightWays.nearest(way[0], way[1])];
    if (slash != null) {
      Rectangle2D body = user.getSeenBox();
      InteractiveSystem.show(new Effect(slash.copy(), body.getCenterX(), body.getCenterY()));
    }
  }
}
