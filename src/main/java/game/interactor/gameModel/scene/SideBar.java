package game.interactor.gamemodel.scene;

import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entities.Player;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * A thin upright bar beside a player, grey, filled from the bottom up in its own colour: on one
 * side of them, in one of the columns there, the first right beside them.
 */
final class SideBar {

  static final int WIDTH = 5;
  static final int HEIGHT = 40;

  /** How far beside the player's box, or the column before, a bar is, in pixels. */
  private static final int GAP = 4;

  private static final Color BACKGROUND = new Color(90, 90, 90, 200);

  private final Color filled;

  /** 1 for the right of the player, -1 for the left. */
  private final int side;

  /** Which column on that side, from 0, right beside the player. */
  private final int column;

  /** Its pictures, by how many pixels of it are filled. */
  private final Map<Integer, Texture> pictures = new HashMap<>();

  SideBar(Color filled, int side, int column) {
    this.filled = filled;
    this.side = side;
    this.column = column;
  }

  /**
   * Places the bar beside a player.
   *
   * @param share how much of it is filled, from 0 to 1
   */
  RenderableItem beside(Player player, double share) {
    int pixels = (int) Math.floor((HEIGHT - 2) * Math.max(0, Math.min(1, share)));
    double[] feet = player.getLocation();
    double out = player.getWidth() / 2.0 + GAP + WIDTH / 2.0 + column * (GAP + WIDTH);
    return new RenderableItem(
        pictures.computeIfAbsent(pixels, this::draw),
        (int) Math.round(feet[0] + side * out),
        (int) Math.round(feet[1] + player.getElevation()
            + (player.getHeight() - HEIGHT) / 2.0));
  }

  private Texture draw(int pixels) {
    BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setColor(BACKGROUND);
    graphics.fillRect(0, 0, WIDTH, HEIGHT);
    graphics.setColor(filled);
    graphics.fillRect(1, HEIGHT - 1 - pixels, WIDTH - 2, pixels);
    graphics.dispose();
    return new Texture(image, WIDTH, HEIGHT);
  }
}
