package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The local player's hp, near the top left corner of the screen, just right of the minimap so
 * as not to cover it: a red bar, with the numbers on it.
 */
public class HealthBar extends Scene {
  private static final long serialVersionUID = 1L;

  /** Where it is on screen: right of the minimap, level with its top. */
  static final int LEFT = Minimap.MARGIN + Minimap.SIZE + 8;
  static final int TOP = Minimap.MARGIN;

  static final int WIDTH = 160;
  static final int HEIGHT = 18;

  private static final Color BACKGROUND = new Color(0, 0, 0, 160);
  private static final Color EMPTY = new Color(70, 18, 18);
  private static final Color FILLED = new Color(214, 44, 44);
  private static final Color SHINE = new Color(255, 120, 110);
  private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 12);

  private final transient Supplier<? extends Entity> owner;

  /** What a bar shows; every bar showing the same shares one picture. */
  private record Hp(int hp, int maxHp) {}

  private transient Map<Hp, Texture> pictures;

  /**
   * Creates the bar.
   *
   * @param owner returns whose hp to show, asked each frame
   */
  public HealthBar(Supplier<? extends Entity> owner) {
    this.owner = owner;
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
    Entity shown = owner.get();
    if (shown == null) {
      return List.of();
    }
    if (pictures == null) {
      pictures = new HashMap<>();
    }
    EntityStats stats = shown.getStats();
    Texture picture = pictures.computeIfAbsent(
        new Hp(stats.getHp(), stats.getMaxHp()), HealthBar::draw);
    return List.of(RenderableData.Layer.onScreen(
        List.of(new RenderableItem(picture, LEFT, TOP))));
  }

  /** Draws the hp as a red bar on dark red, edged in black, with the numbers in its middle. */
  private static Texture draw(Hp hp) {
    BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setColor(BACKGROUND);
    graphics.fillRect(0, 0, WIDTH, HEIGHT);
    graphics.setColor(EMPTY);
    graphics.fillRect(2, 2, WIDTH - 4, HEIGHT - 4);
    int filled = hp.maxHp() <= 0 ? 0 : (WIDTH - 4) * Math.max(0, hp.hp()) / hp.maxHp();
    graphics.setColor(FILLED);
    graphics.fillRect(2, 2, filled, HEIGHT - 4);
    graphics.setColor(SHINE);
    graphics.fillRect(2, 2, filled, 2);
    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    graphics.setFont(FONT);
    FontMetrics metrics = graphics.getFontMetrics();
    String text = hp.hp() + " / " + hp.maxHp();
    int x = (WIDTH - metrics.stringWidth(text)) / 2;
    int y = (HEIGHT - metrics.getHeight()) / 2 + metrics.getAscent();
    graphics.setColor(Color.BLACK);
    graphics.drawString(text, x + 1, y + 1);
    graphics.setColor(Color.WHITE);
    graphics.drawString(text, x, y);
    graphics.dispose();
    return new Texture(image, WIDTH, HEIGHT);
  }
}
