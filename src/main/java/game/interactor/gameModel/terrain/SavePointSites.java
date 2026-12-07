package game.interactor.gamemodel.terrain;

import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * Where save points stand on a world's terrain: about one in every square of {@link
 * GameSettings#SAVE_POINT_SPACING_BLOCKS} blocks a side, chosen at random within {@link
 * GameSettings#SAVE_POINT_SCATTER_BLOCKS} of the square's middle. A save point covers {@link
 * GameSettings#SAVE_POINT_BLOCKS} blocks each way, of level land clear of trees and cave
 * entrances, and is known by the tile under its bottom left corner; a square with no such place
 * among those tried has none. The same terrain and seed always put the save points in the same
 * places.
 */
public final class SavePointSites {

  /** How many tiles of a square are tried before it is left without a save point. */
  private static final int TRIES = 16;

  /** How far a tree's crown reaches over the tiles around its trunk, in blocks. */
  private static final int CROWN_REACH = 2;

  private final Terrain terrain;
  private final Trees trees;
  private final long seed;

  /**
   * Each square's save point, once it has been chosen; empty for a square without one. Safe to
   * read and fill from more than one thread, as a map of the world drawn apart from the game
   * does.
   */
  private final Map<Long, Optional<BlockPos>> chosen = new ConcurrentHashMap<>();

  /**
   * Places the save points of a world.
   *
   * @param terrain the world's terrain
   * @param trees the terrain's trees, which save points stand clear of
   * @param seed the world's seed
   */
  public SavePointSites(Terrain terrain, Trees trees, long seed) {
    this.terrain = terrain;
    this.trees = trees;
    this.seed = seed;
  }

  /**
   * Returns the tiles under the bottom left corners of the save points within an area.
   *
   * @param minBlockX the area's left edge, in blocks
   * @param minBlockY the area's bottom edge, in blocks
   * @param maxBlockX the area's right edge, in blocks
   * @param maxBlockY the area's top edge, in blocks
   * @return the tiles, in no order
   */
  public List<BlockPos> within(int minBlockX, int minBlockY, int maxBlockX, int maxBlockY) {
    int spacing = GameSettings.SAVE_POINT_SPACING_BLOCKS;
    int scatter = GameSettings.SAVE_POINT_SCATTER_BLOCKS;
    List<BlockPos> sites = new ArrayList<>();
    for (int squareX = Math.floorDiv(minBlockX - scatter, spacing);
         squareX <= Math.floorDiv(maxBlockX + scatter, spacing); squareX++) {
      for (int squareY = Math.floorDiv(minBlockY - scatter, spacing);
           squareY <= Math.floorDiv(maxBlockY + scatter, spacing); squareY++) {
        siteOf(squareX, squareY)
            .filter(site -> site.blockX() >= minBlockX && site.blockX() <= maxBlockX
                && site.blockY() >= minBlockY && site.blockY() <= maxBlockY)
            .ifPresent(sites::add);
      }
    }
    return sites;
  }

  /**
   * Returns the square a block is in: each square has one save point at most.
   *
   * @param block a block's coordinate on either axis
   * @return the square's coordinate on that axis
   */
  public static int squareOf(int block) {
    return Math.floorDiv(block, GameSettings.SAVE_POINT_SPACING_BLOCKS);
  }

  /**
   * Returns the tile under the bottom left corner of a square's save point, if it has one; it
   * may lie up to {@link GameSettings#SAVE_POINT_SCATTER_BLOCKS} outside the square.
   *
   * @param squareX the square's column
   * @param squareY the square's row, up the world
   */
  public Optional<BlockPos> inSquare(int squareX, int squareY) {
    return siteOf(squareX, squareY);
  }

  /** Returns the tile under the bottom left corner of a square's save point, if it has one. */
  private Optional<BlockPos> siteOf(int squareX, int squareY) {
    long key = ((long) squareX << 32) ^ (squareY & 0xFFFFFFFFL);
    return chosen.computeIfAbsent(key, square -> choose(squareX, squareY));
  }

  private Optional<BlockPos> choose(int squareX, int squareY) {
    int spacing = GameSettings.SAVE_POINT_SPACING_BLOCKS;
    int scatter = GameSettings.SAVE_POINT_SCATTER_BLOCKS;
    SplittableRandom random = new SplittableRandom(
        seed ^ (squareX * 0x9E3779B97F4A7C15L) ^ (squareY * 0xC2B2AE3D27D4EB4FL));
    int middleX = squareX * spacing + spacing / 2;
    int middleY = squareY * spacing + spacing / 2;
    for (int i = 0; i < TRIES; i++) {
      BlockPos tile = new BlockPos(middleX + random.nextInt(-scatter, scatter + 1),
          middleY + random.nextInt(-scatter, scatter + 1));
      if (isClear(tile)) {
        return Optional.of(tile);
      }
    }
    return Optional.empty();
  }

  /**
   * Returns whether a save point may stand with its bottom left corner on a tile: the blocks it
   * covers, and those beside them, are land of the same height, with no cave entrance among them
   * and no tree's crown over them.
   */
  private boolean isClear(BlockPos corner) {
    int left = corner.blockX();
    int bottom = corner.blockY();
    int blocks = GameSettings.SAVE_POINT_BLOCKS;
    int height = terrain.heightAt(left, bottom);
    if (height == 0) {
      return false; // Water.
    }
    for (int x = left - 1; x <= left + blocks; x++) {
      for (int y = bottom - 1; y <= bottom + blocks; y++) {
        boolean corners = (x == left - 1 || x == left + blocks)
            && (y == bottom - 1 || y == bottom + blocks);
        if (!corners && (terrain.heightAt(x, y) != height
            || terrain.caveEntranceAt(x, y) != null)) {
          return false;
        }
      }
    }
    // A crown is above its trunk, up the screen: trunks just below the blocks cover them.
    for (int x = left - 1; x <= left + blocks; x++) {
      for (int y = bottom - CROWN_REACH; y <= bottom + blocks; y++) {
        if (trees.at(x, y).isPresent()) {
          return false;
        }
      }
    }
    return true;
  }
}
