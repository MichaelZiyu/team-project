package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Supplier;

/**
 * Information about the game, at the left of the screen just under the minimap, while it is
 * shown: for now, which tile the player stands on. It is hidden until it is toggled.
 */
public class GameInfo extends Scene {
  private static final long serialVersionUID = 1L;

  /** How far from the screen's left edge it is, in pixels. */
  private static final int MARGIN = Minimap.MARGIN;

  /** How far from the screen's top edge it is, in pixels: under the minimap. */
  static final int TOP = Minimap.MARGIN + Minimap.SIZE + 6;
  private static final int PADDING = 4;
  private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 13);

  private final transient Supplier<? extends Collidable> player;

  private transient boolean shown;

  /** The text last written, and its picture, kept while it does not change. */
  private transient String written;
  private transient Texture picture;

  /**
   * Creates the information, hidden.
   *
   * @param player returns whose place to show, asked each frame
   */
  public GameInfo(Supplier<? extends Collidable> player) {
    this.player = player;
  }

  /** Shows it if it is hidden, and hides it if it is shown. */
  public void toggle() {
    shown = !shown;
  }

  /** Returns whether it is shown. */
  public boolean isShown() {
    return shown;
  }

  /** Returns what it says now, such as "X: 12  Y: -40", the player's tile. */
  String text() {
    double[] feet = player.get().getLocation();
    return "X: " + Ground.tileAt(feet[0]) + "  Y: " + Ground.tileAt(feet[1]);
  }

  @Override
  public void tick(World world) {
  }

  @Override
  public void loadTexture() {
  }

  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    if (!shown || player.get() == null) {
      return List.of();
    }
    String text = text();
    if (!text.equals(written)) {
      written = text;
      picture = draw(text);
    }
    return List.of(RenderableData.Layer.onScreen(
        List.of(new RenderableItem(picture, MARGIN, TOP))));
  }

  /** Writes white on a dark, see-through box. */
  private static Texture draw(String text) {
    FontRenderContext context = new FontRenderContext(null, true, false);
    int width = (int) Math.ceil(FONT.getStringBounds(text, context).getWidth()) + 2 * PADDING;
    int height = (int) Math.ceil(FONT.getLineMetrics(text, context).getHeight()) + 2 * PADDING;
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    graphics.setColor(new Color(0, 0, 0, 140));
    graphics.fillRect(0, 0, width, height);
    graphics.setFont(FONT);
    FontMetrics metrics = graphics.getFontMetrics();
    graphics.setColor(Color.WHITE);
    graphics.drawString(text, PADDING, PADDING + metrics.getAscent());
    graphics.dispose();
    return new Texture(image, width, height);
  }
}
