package game.interactor.gameModel.terrain.render;

/** Paints chunks of terrain, for the chunks around the camera. */
@FunctionalInterface
public interface ChunkSource {

  /**
   * Paints a chunk. May be called on several background threads at once.
   *
   * @param chunkX the chunk column, in chunks
   * @param chunkY the chunk row, in chunks
   * @param sun how the sun lights the chunk
   * @return the painted chunk
   */
  ChunkImage paint(int chunkX, int chunkY, TerrainLight sun);
}
