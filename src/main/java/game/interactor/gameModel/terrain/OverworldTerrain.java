package game.interactor.gameModel.terrain;

import java.io.Serializable;

import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * The overworld's terrain, generated on demand and kept in a cache.
 *
 * <p>Chunks are generated the first time they are needed. Each has one place in the cache, shared
 * with chunks far away from it, and stays until one of those takes its place; it is simply
 * regenerated if needed again, which gives an equal chunk because generation is deterministic.
 *
 * <p>Reading never waits for another thread, so the game is not held up while the background
 * threads generate and paint the terrain around it.
 */
public final class OverworldTerrain implements Terrain, Serializable {
  private static final long serialVersionUID = 1L;


  /** How many chunks to keep in memory: a square far bigger than any screen. */
  static final int DEFAULT_CACHE_CHUNKS = 32 * 32;

  /** How far from the origin, in blocks, to look for land to spawn on. */
  static final int SPAWN_SEARCH_RADIUS = 2000;

  private final OverworldGenerator generator;
  private final CaveEntrances caves;

  /** A square of chunks, {@link #cacheSide} each way, repeating over the world. */
  private final AtomicReferenceArray<Chunk> cache;

  private final int cacheSide;
  private BlockPos spawn;

  /**
   * Creates terrain backed by a generator.
   *
   * @param generator the generator that creates this world's chunks
   */
  public OverworldTerrain(OverworldGenerator generator) {
    this(generator, DEFAULT_CACHE_CHUNKS);
  }

  /**
   * Creates terrain with a custom cache size. Small sizes are useful for testing eviction.
   *
   * @param generator the generator that creates this world's chunks
   * @param cacheChunks the most chunks to keep in memory; at least 1
   * @throws IllegalArgumentException if {@code cacheChunks} is less than 1
   */
  OverworldTerrain(OverworldGenerator generator, int cacheChunks) {
    if (cacheChunks < 1) {
      throw new IllegalArgumentException("cacheChunks must be at least 1: " + cacheChunks);
    }
    this.generator = generator;
    this.caves = new CaveEntrances(this, generator.seed());
    this.cacheSide = (int) Math.sqrt(cacheChunks);
    this.cache = new AtomicReferenceArray<>(cacheSide * cacheSide);
  }

  /**
   * Creates the overworld terrain for a seed.
   *
   * @param seed the world seed; equal seeds always produce identical terrain
   * @return the terrain for that seed
   */
  public static OverworldTerrain fromSeed(long seed) {
    return new OverworldTerrain(new OverworldGenerator(seed));
  }

  @Override
  public BlockType blockAt(int blockX, int blockY) {
    return chunkContaining(blockX, blockY)
        .blockAt(TerrainCoordinates.blockToLocal(blockX), TerrainCoordinates.blockToLocal(blockY));
  }

  @Override
  public int heightAt(int blockX, int blockY) {
    return chunkContaining(blockX, blockY)
        .heightAt(TerrainCoordinates.blockToLocal(blockX), TerrainCoordinates.blockToLocal(blockY));
  }

  @Override
  public CaveEntrance caveEntranceAt(int blockX, int blockY) {
    return caves.at(blockX, blockY);
  }

  @Override
  public List<CaveEntrance> caveEntrancesNear(double worldX, double worldY, double radiusPx) {
    return caves.near(worldX, worldY, radiusPx);
  }

  @Override
  public Biome biomeAt(int blockX, int blockY) {
    return generator.biomeAt(blockX, blockY);
  }

  @Override
  public Chunk chunkAt(int chunkX, int chunkY) {
    int place =
        Math.floorMod(chunkX, cacheSide) * cacheSide + Math.floorMod(chunkY, cacheSide);
    Chunk chunk = cache.get(place);
    if (chunk == null || chunk.getChunkX() != chunkX || chunk.getChunkY() != chunkY) {
      // Two threads may both generate it, which is harmless: they make equal chunks.
      chunk = generator.generate(chunkX, chunkY);
      cache.set(place, chunk);
    }
    return chunk;
  }

  /**
   * {@inheritDoc}
   *
   * <p>Checks squares of growing size around the origin and picks the land block nearest the
   * origin in the first square that contains any.
   *
   * @throws IllegalStateException if there is no land within {@value #SPAWN_SEARCH_RADIUS}
   *     blocks of the origin
   */
  @Override
  public synchronized BlockPos spawnPoint() {
    if (spawn == null) {
      spawn = findSpawn();
    }
    return spawn;
  }

  private BlockPos findSpawn() {
    for (int radius = 0; radius <= SPAWN_SEARCH_RADIUS; radius++) {
      BlockPos best = null;
      // Only the edge of each square is new; the inside was already checked by smaller squares.
      for (int i = -radius; i <= radius; i++) {
        best = closerLand(best, i, -radius);
        best = closerLand(best, i, radius);
        best = closerLand(best, -radius, i);
        best = closerLand(best, radius, i);
      }
      if (best != null) {
        return best;
      }
    }
    throw new IllegalStateException("no land within " + SPAWN_SEARCH_RADIUS + " blocks of spawn");
  }

  /** Returns whichever is closer to the origin: {@code best}, or the given block if it is land. */
  private BlockPos closerLand(BlockPos best, int blockX, int blockY) {
    if (heightAt(blockX, blockY) == 0) {
      return best;
    }
    long distance = distanceSquared(blockX, blockY);
    if (best == null || distance < distanceSquared(best.blockX(), best.blockY())) {
      return new BlockPos(blockX, blockY);
    }
    return best;
  }

  private static long distanceSquared(int blockX, int blockY) {
    return (long) blockX * blockX + (long) blockY * blockY;
  }

  private Chunk chunkContaining(int blockX, int blockY) {
    int chunkX = TerrainCoordinates.blockToChunk(blockX);
    int chunkY = TerrainCoordinates.blockToChunk(blockY);
    return chunkAt(chunkX, chunkY);
  }
}
