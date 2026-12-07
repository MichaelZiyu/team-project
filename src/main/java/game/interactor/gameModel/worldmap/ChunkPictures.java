package game.interactor.gamemodel.worldmap;

import java.awt.image.BufferedImage;

/** Pictures of the terrain, one for each chunk, a pixel for each block, that a map is drawn from. */
@FunctionalInterface
public interface ChunkPictures {

  /**
   * Returns a chunk's picture: its top row is the chunk's top, up the world.
   *
   * @param chunkX the chunk's column, in chunks
   * @param chunkY the chunk's row, in chunks, up the world
   * @return the picture, or null while it is not ready yet
   */
  BufferedImage chunk(int chunkX, int chunkY);
}
