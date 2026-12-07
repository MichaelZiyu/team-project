package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.fixtures.Fixture;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Shows the player what pressing the interact key would use: a box with the key in it, over the
 * fixture they would use, while there is one within their reach.
 */
public class InteractPrompt extends Scene {
  private static final long serialVersionUID = 1L;

  /** The key that interacts, as written in the box. */
  private static final String KEY = "F";

  private static final int SIZE = 20;

  /** How far above the fixture's picture the box is, in pixels. */
  private static final int GAP = 4;

  private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);

  private final transient Supplier<? extends Collidable> player;

  private transient Texture box;

  /**
   * Creates the prompt.
   *
   * @param player returns whose reach to show it in, asked each frame
   */
  public InteractPrompt(Supplier<? extends Collidable> player) {
    this.player = player;
  }

  @Override
  public void tick(World world) {
  }

  @Override
  public void loadTexture() {
    box = drawBox();
  }

  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    Collidable user = player.get();
    Optional<Fixture> usable =
        user == null ? Optional.empty() : InteractiveSystem.findUsable(user);
    if (usable.isEmpty() || usable.get().getTexture() == null) {
      return List.of();
    }
    if (box == null) {
      box = drawBox();
    }
    Fixture fixture = usable.get();
    double[] foot = fixture.getLocation();
    int top = (int) Math.round(foot[1] + fixture.getElevation())
        + fixture.getTexture().getHeight() + GAP;
    return List.of(RenderableData.Layer.inWorld(
        List.of(new RenderableItem(box, (int) Math.round(foot[0]), top))));
  }

  /** Draws the key, white in a white-edged dark box. */
  private static Texture drawBox() {
    BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setRenderingHint(
        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    graphics.setColor(new Color(0, 0, 0, 170));
    graphics.fillRoundRect(1, 1, SIZE - 2, SIZE - 2, 6, 6);
    graphics.setColor(Color.WHITE);
    graphics.setStroke(new BasicStroke(1.5f));
    graphics.drawRoundRect(1, 1, SIZE - 3, SIZE - 3, 6, 6);
    graphics.setFont(FONT);
    FontMetrics metrics = graphics.getFontMetrics();
    graphics.drawString(KEY, (SIZE - metrics.stringWidth(KEY)) / 2,
        (SIZE - metrics.getHeight()) / 2 + metrics.getAscent());
    graphics.dispose();
    return new Texture(image, SIZE, SIZE);
  }
}
