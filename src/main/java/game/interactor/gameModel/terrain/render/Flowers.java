package game.interactor.gameModel.terrain.render;

import java.util.List;

/**
 * Which grass tiles have a flower growing on them, and which flower.
 *
 * <p>About one grass tile in {@link #ONE_IN} has a flower. Which ones, and which flower each has,
 * comes from the tile's position alone, so the same tiles always flower the same way, whenever and
 * however they are drawn. The flowers to choose from are listed here, one image folder each under
 * {@link #TEXTURE_FOLDER}.
 */
final class Flowers {

  /** Image folder, under the textures root, holding one image folder per flower. */
  static final String TEXTURE_FOLDER = TileRenderable.TEXTURE_FOLDER + "flowers/";

  /** On average, one grass tile in this many has a flower. */
  static final int ONE_IN = 12;

  private static final List<String> NAMES = findFlowers();

  private Flowers() {}

  /**
   * Returns the flowers there are to choose from.
   *
   * @return each flower's name (its image folder's name), in alphabetical order
   */
  static List<String> names() {
    return NAMES;
  }

  /**
   * Returns the flower growing on a grass tile, if any.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @return the flower's name, or {@code null} if this tile has none
   */
  static String at(int blockX, int blockY) {
    if (NAMES.isEmpty()) {
      return null;
    }
    long hash = mix(blockX * 0x9E3779B97F4A7C15L + blockY * 0xC2B2AE3D27D4EB4FL + 0x51F1E);
    if (Long.remainderUnsigned(hash, ONE_IN) != 0) {
      return null;
    }
    // The rest of the hash picks the flower, so it does not depend on whether the tile flowers.
    return NAMES.get((int) Long.remainderUnsigned(hash / ONE_IN, NAMES.size()));
  }

  /** Scrambles a number so that neighbouring tiles get unrelated results. */
  private static long mix(long z) {
    z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
    z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
    return z ^ (z >>> 31);
  }

  /** Returns the flowers there are: one image folder each, under {@link #TEXTURE_FOLDER}. */
  private static List<String> findFlowers() {
    return List.of(
          "allium-1",
          "allium-2",
          "allium-3",
          "blue-orchid",
          "bluet-1",
          "bluet-2",
          "bluet-3",
          "cornflower-1",
          "cornflower-2",
          "cornflower-3",
          "daisy-1",
          "daisy-2",
          "daisy-3",
          "dandelion-1",
          "dandelion-2",
          "dandelion-3",
          "dandelion-4",
          "lily-of-the-valley-1",
          "lily-of-the-valley-2",
          "lily-of-the-valley-3",
          "poppy-1",
          "poppy-2",
          "poppy-3",
          "poppy-4",
          "tulip-orange-1",
          "tulip-orange-2",
          "tulip-pink-1",
          "tulip-pink-2",
          "tulip-red-1",
          "tulip-red-2",
          "tulip-white-1",
          "tulip-white-2",
          "wither-rose");
  }

}
