package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Hold;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows the player held by a grab how to break free, over their head: the shield key in a box,
 * pressed down each time they press it, and round the box's edge how far they have struggled,
 * filling up clockwise from the top until they are free.
 */
public class StrugglePrompt extends Scene {
  private static final long serialVersionUID = 1L;

  /** The key that struggles, as written in the box. */
  static final String KEY = "K";

  /** How wide and high the key's box is, in pixels. */
  private static final int BOX = 30;

  /** How far out of the box its edge of progress runs, in pixels. */
  private static final int RING_GAP = 4;

  /** How wide the picture is: the box, its edge of progress, and room to spare. */
  static final int SIZE = BOX + 2 * RING_GAP + 8;

  /** How far above the player's head the picture is, in pixels. */
  private static final int GAP = 10;

  /** How long a press is seen, the key springing back up, in ticks. */
  private static final int PRESS_TICKS = 9;

  /** How far a press pushes the key down, in pixels. */
  private static final double PRESS_DEPTH = 3;

  /** How much of the way to how far they struggled the edge fills each frame. */
  private static final double FILL = 0.35;

  private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 17);
  private static final Color SHADE = new Color(0, 0, 0, 185);
  private static final Color KEY_FACE = new Color(36, 38, 46, 235);
  private static final Color KEY_FACE_PRESSED = new Color(92, 80, 40, 245);
  private static final Color KEY_SIDE = new Color(14, 14, 18, 235);
  private static final Color TRACK = new Color(255, 255, 255, 70);
  private static final Color PROGRESS = new Color(255, 206, 70);

  private final transient Supplier<? extends Entity> player;

  /** How far the edge is filled now, catching up with how far they struggled. */
  private transient double shown;

  /** How many frames it has been shown for, which its glow goes by. */
  private transient int frames;

  /**
   * Creates the prompt.
   *
   * @param player returns the player on this computer, asked each frame
   */
  public StrugglePrompt(Supplier<? extends Entity> player) {
    this.player = player;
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
    Entity held = player == null ? null : player.get();
    Hold hold = held == null ? null : held.getHold();
    if (hold == null || !hold.canStruggle()) {
      shown = 0;
      frames = 0;
      return List.of();
    }
    frames++;
    shown += (hold.getProgress() - shown) * FILL;
    double press = Math.max(0, 1 - hold.getTicksSincePress() / (double) PRESS_TICKS);
    Texture picture = draw(shown, press, frames);
    double[] feet = held.getLocation();
    int bottom = (int) Math.round(feet[1] + held.getElevation()) + held.getHeight() + GAP;
    return List.of(RenderableData.Layer.inWorld(
        List.of(new RenderableItem(picture, (int) Math.round(feet[0]), bottom))));
  }

  /**
   * Draws the prompt.
   *
   * @param progress how far the edge is filled, from 0 to 1
   * @param press how far down the key is pushed, from 0, up, to 1, all the way down
   * @param frame how many frames it has been shown for
   */
  static Texture draw(double progress, double press, int frame) {
    BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    double left = (SIZE - BOX) / 2.0;
    double top = (SIZE - BOX) / 2.0 - 1;
    double depth = PRESS_DEPTH * ease(press);

    // The edge of progress, round the box: a faint track, filled in gold.
    double ringLeft = left - RING_GAP;
    double ringTop = top - RING_GAP;
    double ringSize = BOX + 2 * RING_GAP;
    Path2D ring = clockwiseFromTop(ringLeft, ringTop, ringSize, ringSize, 10);
    graphics.setColor(SHADE);
    graphics.fill(new RoundRectangle2D.Double(
        ringLeft - 1, ringTop - 1, ringSize + 2, ringSize + 2 + PRESS_DEPTH, 12, 12));
    graphics.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    graphics.setColor(TRACK);
    graphics.draw(ring);
    if (progress > 0.001) {
      double glow = 0.5 + 0.5 * Math.sin(frame * 2 * Math.PI / 40);
      graphics.setColor(new Color(PROGRESS.getRed(), PROGRESS.getGreen(), PROGRESS.getBlue(),
          (int) (205 + 50 * glow)));
      graphics.draw(partOf(ring, progress));
    }

    // The key: its side, seen below its face while it is up, hidden as it goes down.
    graphics.setColor(KEY_SIDE);
    graphics.fill(new RoundRectangle2D.Double(left, top + PRESS_DEPTH, BOX, BOX, 8, 8));
    graphics.setColor(press > 0 ? blend(KEY_FACE, KEY_FACE_PRESSED, press) : KEY_FACE);
    RoundRectangle2D face = new RoundRectangle2D.Double(left, top + depth, BOX, BOX, 8, 8);
    graphics.fill(face);
    graphics.setColor(Color.WHITE);
    graphics.setStroke(new BasicStroke(1.5f));
    graphics.draw(new RoundRectangle2D.Double(left + 0.75, top + depth + 0.75,
        BOX - 1.5, BOX - 1.5, 8, 8));
    graphics.setFont(FONT);
    FontMetrics metrics = graphics.getFontMetrics();
    graphics.drawString(KEY,
        (float) (left + (BOX - metrics.stringWidth(KEY)) / 2.0),
        (float) (top + depth + (BOX - metrics.getHeight()) / 2.0 + metrics.getAscent()));
    graphics.dispose();
    return new Texture(image, SIZE, SIZE);
  }

  /** Eases a press in: quick to go down, slow to spring back up. */
  private static double ease(double press) {
    return 1 - Math.pow(1 - press, 3);
  }

  private static Color blend(Color from, Color to, double share) {
    return new Color(
        (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * share),
        (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * share),
        (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * share),
        (int) Math.round(from.getAlpha() + (to.getAlpha() - from.getAlpha()) * share));
  }

  /** Returns a rounded square's edge, going clockwise from the middle of its top. */
  static Path2D clockwiseFromTop(double left, double top, double width, double height,
      double radius) {
    double right = left + width;
    double bottom = top + height;
    Path2D path = new Path2D.Double();
    path.moveTo(left + width / 2, top);
    path.lineTo(right - radius, top);
    path.quadTo(right, top, right, top + radius);
    path.lineTo(right, bottom - radius);
    path.quadTo(right, bottom, right - radius, bottom);
    path.lineTo(left + radius, bottom);
    path.quadTo(left, bottom, left, bottom - radius);
    path.lineTo(left, top + radius);
    path.quadTo(left, top, left + radius, top);
    path.lineTo(left + width / 2, top);
    return path;
  }

  /** Returns as much of a path as a share of its length, from its start. */
  static Path2D partOf(Path2D path, double share) {
    List<double[]> points = new ArrayList<>();
    double[] at = new double[6];
    for (PathIterator it = path.getPathIterator(null, 0.25); !it.isDone(); it.next()) {
      int kind = it.currentSegment(at);
      if (kind == PathIterator.SEG_MOVETO || kind == PathIterator.SEG_LINETO) {
        points.add(new double[] {at[0], at[1]});
      }
    }
    double total = 0;
    for (int i = 1; i < points.size(); i++) {
      total += distance(points.get(i - 1), points.get(i));
    }
    double left = total * Math.max(0, Math.min(1, share));
    Path2D part = new Path2D.Double();
    part.moveTo(points.get(0)[0], points.get(0)[1]);
    for (int i = 1; i < points.size() && left > 0; i++) {
      double[] from = points.get(i - 1);
      double[] to = points.get(i);
      double step = distance(from, to);
      if (step <= left) {
        part.lineTo(to[0], to[1]);
        left -= step;
      } else {
        double t = left / step;
        part.lineTo(from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t);
        left = 0;
      }
    }
    return part;
  }

  private static double distance(double[] a, double[] b) {
    return Math.hypot(b[0] - a[0], b[1] - a[1]);
  }
}
