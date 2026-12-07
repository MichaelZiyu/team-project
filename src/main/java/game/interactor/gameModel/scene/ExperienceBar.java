package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.settings.GameSettings;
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
 * The local player's experience, just above the hotbar and as long as it: a thin green bar,
 * filling up towards the next level, with their level written over its middle.
 */
public class ExperienceBar extends Scene {
  private static final long serialVersionUID = 1L;

  /** How tall the bar itself is, in pixels. */
  static final int BAR_HEIGHT = 7;

  /** How tall the level written over it is, in pixels. */
  private static final int TEXT_HEIGHT = 15;

  /** The gap between the bar and the hotbar, in pixels. */
  static final int GAP = 3;

  private static final Color BACKGROUND = new Color(0, 0, 0, 170);
  private static final Color FILLED = new Color(110, 222, 60);
  private static final Color SHINE = new Color(190, 255, 140);
  private static final Color LEVEL = new Color(150, 255, 90);
  private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);

  private final transient Supplier<? extends Entity> owner;
  private final int viewWidth;
  private final int viewHeight;

  /** What a bar shows; every bar showing the same shares one picture. */
  private record Progress(int level, int exp) {}

  private transient Map<Progress, Texture> pictures;

  /**
   * Creates the bar.
   *
   * @param owner returns whose experience to show, asked each frame
   * @param viewWidth the width of the screen it is drawn on, in pixels
   * @param viewHeight the height of the screen it is drawn on, in pixels
   */
  public ExperienceBar(Supplier<? extends Entity> owner, int viewWidth, int viewHeight) {
    this.owner = owner;
    this.viewWidth = viewWidth;
    this.viewHeight = viewHeight;
  }

  @Override
  public void tick(World world) {
  }

  @Override
  public void loadTexture() {
  }

  /** Returns where the bar's top edge is on screen: just above the hotbar. */
  int barTop() {
    return viewHeight - Hotbar.BOTTOM_GAP - Hotbar.BAR_HEIGHT - GAP - BAR_HEIGHT;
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
        new Progress(stats.getLevel(), stats.getExp()), ExperienceBar::draw);
    return List.of(RenderableData.Layer.onScreen(List.of(new RenderableItem(
        picture, (viewWidth - Hotbar.BAR_WIDTH) / 2, barTop() - TEXT_HEIGHT))));
  }

  /** Draws the bar at the bottom of the picture, the level above the middle of it. */
  private static Texture draw(Progress progress) {
    int width = Hotbar.BAR_WIDTH;
    int height = TEXT_HEIGHT + BAR_HEIGHT;
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setColor(BACKGROUND);
    graphics.fillRect(0, TEXT_HEIGHT, width, BAR_HEIGHT);
    int filled = (width - 2) * Math.min(progress.exp(), GameSettings.MAX_EXP)
        / GameSettings.MAX_EXP;
    graphics.setColor(FILLED);
    graphics.fillRect(1, TEXT_HEIGHT + 1, filled, BAR_HEIGHT - 2);
    graphics.setColor(SHINE);
    graphics.fillRect(1, TEXT_HEIGHT + 1, filled, 1);

    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    graphics.setFont(FONT);
    FontMetrics metrics = graphics.getFontMetrics();
    String level = String.valueOf(progress.level());
    int x = (width - metrics.stringWidth(level)) / 2;
    int y = TEXT_HEIGHT - 2;
    // Edged in black all round, so it reads on any ground.
    graphics.setColor(Color.BLACK);
    for (int[] edge : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
      graphics.drawString(level, x + edge[0], y + edge[1]);
    }
    graphics.setColor(LEVEL);
    graphics.drawString(level, x, y);
    graphics.dispose();
    return new Texture(image, width, height);
  }
}
