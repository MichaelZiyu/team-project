package game.interactor.gameModel.scene.cave.render;

import game.interactor.gameModel.core.Texture;
import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * The darkness of a cave, laid over the whole view: a dim olive-brown gloom, with a soft circle of
 * light around the player, as if they carried a lantern.
 *
 * <p>Near the player the cave is only dimmed, with a warm tint; from {@link #LIT_RADIUS_PX} it
 * fades smoothly to the gloom at {@link #DARK_RADIUS_PX}. The gloom is not quite opaque, so the
 * cave far from the player stays just visible, tinted like the rock in lamplight. The camera always
 * centres on the player, so the light is painted once and fixed to the view. Ported from the
 * terrain preview, for caves seen from the side.
 */
public final class CaveDarkness {

  /** How far from the player the lantern is at its brightest, in pixels. */
  public static final double LIT_RADIUS_PX = 70;

  /** How far from the player the light has faded fully to gloom, in pixels. */
  public static final double DARK_RADIUS_PX = 430;

  /** How much of the cave the gloom hides even right by the player, from 0 to 1. */
  static final double LIT_OPACITY = 0.22;

  /** The colour of the gloom far from the player. */
  static final Color GLOOM = new Color(18, 16, 7);

  /** How much of the cave the gloom hides, from 0 (none) to 1 (all). */
  static final double GLOOM_OPACITY = 0.9;

  /** The warm colour of the dimming right around the player. */
  static final Color LANTERN = new Color(70, 52, 22);

  /** How far the light's middle is above the player's feet, in pixels, so it centres on them. */
  static final int LIGHT_ABOVE_FEET_PX = 32;

  private final Texture texture;

  /**
   * Creates the darkness for a view of the given size.
   *
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   */
  public CaveDarkness(int viewWidthPx, int viewHeightPx) {
    BufferedImage image = new BufferedImage(viewWidthPx, viewHeightPx, BufferedImage.TYPE_INT_ARGB);
    image.setRGB(
        0, 0, viewWidthPx, viewHeightPx, paintLight(viewWidthPx, viewHeightPx), 0, viewWidthPx);
    this.texture = new Texture(image, viewWidthPx, viewHeightPx);
  }

  /**
   * Returns the darkness, to lay over the whole view, from its top-left corner.
   *
   * @return the picture, as big as the view
   */
  public Texture texture() {
    return texture;
  }

  /**
   * Returns how dark the cave is at a distance from the light's middle.
   *
   * @param distancePx the distance, in pixels
   * @return from 0 (fully lit) to 1 (full gloom)
   */
  static double darknessAt(double distancePx) {
    double t = (distancePx - LIT_RADIUS_PX) / (DARK_RADIUS_PX - LIT_RADIUS_PX);
    t = Math.max(0, Math.min(1, t));
    return t * t * (3 - 2 * t);
  }

  /** Paints the lantern's light fading into gloom, as ARGB pixels row by row. */
  private static int[] paintLight(int width, int height) {
    int[] pixels = new int[width * height];
    double lightX = width / 2.0;
    double lightY = height / 2.0 - LIGHT_ABOVE_FEET_PX;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        double dark = darknessAt(Math.hypot(x + 0.5 - lightX, y + 0.5 - lightY));
        // From the lantern's warm dimness near the player to the gloom far away.
        double opacity = LIT_OPACITY + (GLOOM_OPACITY - LIT_OPACITY) * dark;
        int red = mix(LANTERN.getRed(), GLOOM.getRed(), dark);
        int green = mix(LANTERN.getGreen(), GLOOM.getGreen(), dark);
        int blue = mix(LANTERN.getBlue(), GLOOM.getBlue(), dark);
        int alpha = (int) Math.round(opacity * 255);
        pixels[y * width + x] = alpha << 24 | red << 16 | green << 8 | blue;
      }
    }
    return pixels;
  }

  private static int mix(int from, int to, double amount) {
    return (int) Math.round(from + (to - from) * amount);
  }
}
