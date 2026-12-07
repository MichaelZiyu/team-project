package game.interactor.gamemodel.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.settings.GameSettings;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class SavePointSitesTest {

  private static final long SEED = 42L;

  /** How many squares a side the area looked at is. */
  private static final int SQUARES = 10;

  private static SavePointSites sites(long seed) {
    Terrain terrain = OverworldTerrain.fromSeed(seed);
    return new SavePointSites(terrain, new Trees(terrain, seed), seed);
  }

  private static List<BlockPos> inArea(SavePointSites sites) {
    int side = SQUARES * GameSettings.SAVE_POINT_SPACING_BLOCKS;
    return sites.within(-side / 2, -side / 2, side / 2 - 1, side / 2 - 1);
  }

  @Test
  void aboutOneSavePointStandsInEverySquare() {
    List<BlockPos> savePoints = inArea(sites(SEED));
    assertTrue(savePoints.size() > SQUARES * SQUARES * 0.6, "savePoints: " + savePoints.size());
    assertTrue(savePoints.size() <= SQUARES * SQUARES + 2 * SQUARES, "savePoints: " + savePoints.size());
    int apart = GameSettings.SAVE_POINT_SPACING_BLOCKS - 2 * GameSettings.SAVE_POINT_SCATTER_BLOCKS;
    for (BlockPos one : savePoints) {
      for (BlockPos other : savePoints) {
        assertTrue(one.equals(other) || Math.max(Math.abs(one.blockX() - other.blockX()),
            Math.abs(one.blockY() - other.blockY())) >= apart, "spread out: " + one + other);
      }
    }
  }

  @Test
  void theSameSeedPutsThemInTheSamePlaces() {
    assertEquals(new HashSet<>(inArea(sites(SEED))), new HashSet<>(inArea(sites(SEED))));
    assertNotEquals(new HashSet<>(inArea(sites(SEED))), new HashSet<>(inArea(sites(7L))));
  }

  @Test
  void eachStandsOnLevelLandClearOfTreesAndCaves() {
    Terrain terrain = OverworldTerrain.fromSeed(SEED);
    Trees trees = new Trees(terrain, SEED);
    for (BlockPos savePoint : inArea(sites(SEED))) {
      int left = savePoint.blockX();
      int bottom = savePoint.blockY();
      int height = terrain.heightAt(left, bottom);
      assertTrue(height > 0, "on land: " + savePoint);
      int blocks = GameSettings.SAVE_POINT_BLOCKS;
      for (int x = left; x < left + blocks; x++) {
        for (int y = bottom - 1; y < bottom + blocks; y++) { // and where players come back
          assertEquals(height, terrain.heightAt(x, y), "level: " + savePoint);
          assertTrue(trees.at(x, y).isEmpty(), "no trunk: " + savePoint);
          assertNull(terrain.caveEntranceAt(x, y), "no cave: " + savePoint);
        }
        assertTrue(trees.at(x, bottom - 2).isEmpty(), "no crown over it: " + savePoint);
      }
    }
  }

  @Test
  void onlyThoseWithinTheAreaAreGiven() {
    SavePointSites sites = sites(SEED);
    for (BlockPos savePoint : sites.within(10, -20, 60, 30)) {
      assertTrue(savePoint.blockX() >= 10 && savePoint.blockX() <= 60, savePoint.toString());
      assertTrue(savePoint.blockY() >= -20 && savePoint.blockY() <= 30, savePoint.toString());
    }
  }
}
