package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.terrain.BlockType;
import game.interactor.gamemodel.terrain.Terrain;
import game.interactor.gamemodel.terrain.TerrainCoordinates;
import game.interactor.gamemodel.terrain.Tree;
import game.interactor.gamemodel.terrain.Trees;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The map's pictures of the terrain, one for each chunk, a pixel for each block, kept once made:
 * the top row of a picture is the chunk's top, up the world. Safe to use from any thread.
 */
public final class TerrainMapTiles implements ChunkPictures {

  /** How many chunks' pictures are kept at most, before they are all made again. */
  private static final int MOST_KEPT = 4096;

  private static final int SIZE = TerrainCoordinates.CHUNK_SIZE;

  private final Terrain terrain;
  private final Trees trees;
  private final Map<Long, BufferedImage> pictures = new ConcurrentHashMap<>();

  /**
   * Creates the pictures of a terrain.
   *
   * @param terrain the terrain
   * @param trees the trees growing on it, shown as their crowns
   */
  public TerrainMapTiles(Terrain terrain, Trees trees) {
    this.terrain = terrain;
    this.trees = trees;
  }

  /** Returns a chunk's picture, making it first if it has not been made yet. */
  @Override
  public BufferedImage chunk(int chunkX, int chunkY) {
    long key = key(chunkX, chunkY);
    BufferedImage picture = pictures.get(key);
    if (picture == null) {
      if (pictures.size() >= MOST_KEPT) {
        pictures.clear();
      }
      // Made outside the map, so that no other thread waits for it; two threads making the
      // same picture is harmless.
      picture = paint(chunkX, chunkY);
      pictures.put(key, picture);
    }
    return picture;
  }

  /**
   * Returns a chunk's picture if it has been made, without making it.
   *
   * @return the picture, or null if it has not been made
   */
  public BufferedImage made(int chunkX, int chunkY) {
    return pictures.get(key(chunkX, chunkY));
  }

  /** Forgets every picture made. */
  public void forget() {
    pictures.clear();
  }

  private static long key(int chunkX, int chunkY) {
    return (long) chunkX << 32 | (chunkY & 0xFFFFFFFFL);
  }

  private BufferedImage paint(int chunkX, int chunkY) {
    BufferedImage picture = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
    int left = chunkX * SIZE;
    int bottom = chunkY * SIZE;
    for (int x = 0; x < SIZE; x++) {
      int above = terrain.heightAt(left + x, bottom + SIZE);
      for (int y = SIZE - 1; y >= 0; y--) {
        int blockX = left + x;
        int blockY = bottom + y;
        int height = terrain.heightAt(blockX, blockY);
        BlockType type = terrain.blockAt(blockX, blockY);
        picture.setRGB(x, SIZE - 1 - y, MapPalette.tile(type, height, above));
        above = height;
      }
    }
    int crown = MapPalette.tree().getRGB();
    for (Tree tree : trees.within(left, bottom, left + SIZE - 1, bottom + SIZE - 1)) {
      picture.setRGB(tree.blockX() - left, SIZE - 1 - (tree.blockY() - bottom), crown);
    }
    return picture;
  }
}
