package game.interactor.gamemodel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.gamemodel.terrain.OverworldTerrain;
import game.interactor.gamemodel.terrain.Terrain;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class ChunkPainterTest {

  private static final int VIEW_WIDTH = 800;
  private static final int VIEW_HEIGHT = 600;

  private final Terrain terrain = OverworldTerrain.fromSeed(42L);

  @Test
  void chunkImageIsTallEnoughForItsHighestTile() {
    ChunkImage chunk = new ChunkPainter(terrain, new TerrainImages(new game.data.TextureFactory()))
        .paint(-2, 3, TerrainLight.DEFAULT);
    int maxHeight = 0;
    for (int x = -32; x < -16; x++) {
      for (int y = 48; y < 64; y++) {
        maxHeight = Math.max(maxHeight, terrain.heightAt(x, y));
      }
    }
    assertEquals(1024, chunk.image().getWidth());
    assertEquals(1024 + maxHeight * TileRenderable.STEP_HEIGHT_PX, chunk.image().getHeight());
    assertEquals(-2, chunk.chunkX());
    assertEquals(3, chunk.chunkY());
    assertEquals(3 * 1024, chunk.bottomPx());
  }

  @Test
  void raisedTilesLeaveTransparentSpaceAboveLowerOnes() {
    ChunkImage chunk = new ChunkPainter(terrain, new TerrainImages(new game.data.TextureFactory()))
        .paint(0, 0, TerrainLight.DEFAULT);
    BufferedImage image = chunk.image();
    int transparent = 0;
    for (int x = 0; x < image.getWidth(); x += 4) {
      if ((image.getRGB(x, 0) >>> 24) == 0) {
        transparent++;
      }
    }
    // The top row of pixels only holds the tallest tiles; everywhere else is see-through.
    assertTrue(transparent > 0, "expected see-through space above lower tiles");
  }

  /** Treats colours within one step per channel as equal, to allow for rounding in blending. */
  private static boolean sameColour(int first, int second) {
    for (int shift = 0; shift <= 24; shift += 8) {
      int a = (first >>> shift) & 0xFF;
      int b = (second >>> shift) & 0xFF;
      if (Math.abs(a - b) > 1) {
        return false;
      }
    }
    return true;
  }

  @Test
  void chunksArePaintedInTheLightGiven() {
    ChunkPainter painter =
        new ChunkPainter(terrain, new TerrainImages(new game.data.TextureFactory()));
    BufferedImage day = painter.paint(-2, 3, TerrainLight.DEFAULT).image();
    BufferedImage night = painter.paint(-2, 3, TerrainLight.NIGHT).image();
    int different = 0;
    for (int y = 0; y < day.getHeight(); y += 8) {
      for (int x = 0; x < day.getWidth(); x += 8) {
        if (day.getRGB(x, y) != night.getRGB(x, y)) {
          different++;
        }
      }
    }
    assertTrue(different > 100, "sunlight changes how the chunk is painted: " + different);
  }
}
