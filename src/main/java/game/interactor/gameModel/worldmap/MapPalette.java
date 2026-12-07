package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.terrain.BlockType;
import java.awt.Color;

/**
 * The colour each kind of block is shown in on a map: not its picture, which is far too fine to
 * shrink to a pixel, but one colour standing for it, as maps of generated worlds are usually
 * drawn. Higher land is a little lighter, and the edge of a rise is lit or shaded, so that hills
 * and cliffs can be told apart.
 */
final class MapPalette {

  /** How much lighter each block of height makes land, as a share. */
  private static final double LIGHTER_PER_LEVEL = 0.018;

  /** How much lighter land higher than the land above it on the map is, as a share. */
  private static final double RISE_LIGHT = 0.16;

  /** How much darker land lower than the land above it on the map is, as a share. */
  private static final double DROP_SHADE = 0.22;

  private MapPalette() {
  }

  /** Returns the colour standing for a kind of block. */
  static Color of(BlockType type) {
    return switch (type) {
      case GRASS -> new Color(96, 158, 74);
      case DIRT -> new Color(134, 98, 66);
      case SAND -> new Color(219, 199, 138);
      case STONE -> new Color(128, 128, 134);
      case SNOW -> new Color(236, 241, 247);
      case WATER -> new Color(58, 104, 186);
      case AIR -> new Color(16, 16, 20);
    };
  }

  /** Returns the colour of a tree's crown, seen from above. */
  static Color tree() {
    return new Color(44, 96, 46);
  }

  /**
   * Returns the colour of a tile on the map.
   *
   * @param type its kind of block
   * @param height how high it is, in blocks
   * @param heightAbove how high the tile above it on the map, up the world, is
   * @return its colour, as an opaque RGB value
   */
  static int tile(BlockType type, int height, int heightAbove) {
    Color base = of(type);
    double light = 1;
    if (type != BlockType.WATER) {
      light += height * LIGHTER_PER_LEVEL;
      if (height > heightAbove) {
        light += RISE_LIGHT;
      } else if (height < heightAbove) {
        light -= DROP_SHADE;
      }
    }
    return 0xFF000000
        | channel(base.getRed(), light) << 16
        | channel(base.getGreen(), light) << 8
        | channel(base.getBlue(), light);
  }

  private static int channel(int value, double light) {
    return (int) Math.max(0, Math.min(255, Math.round(value * light)));
  }
}
