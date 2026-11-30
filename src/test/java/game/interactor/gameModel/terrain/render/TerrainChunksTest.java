package game.interactor.gameModel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.outputData.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TerrainChunksTest {

  private static final int CHUNK_PX = 1024;

  /** Paints plain chunks on the calling thread, counting how many, with water on every chunk. */
  private static final class FakePainter implements ChunkSource {
    final List<TerrainLight> lights = new ArrayList<>();

    @Override
    public ChunkImage paint(int chunkX, int chunkY, TerrainLight sun) {
      lights.add(sun);
      BufferedImage image = new BufferedImage(CHUNK_PX, CHUNK_PX, BufferedImage.TYPE_INT_ARGB);
      BufferedImage water = new BufferedImage(CHUNK_PX, CHUNK_PX, BufferedImage.TYPE_INT_ARGB);
      return new ChunkImage(chunkX, chunkY, image, chunkY * CHUNK_PX, water);
    }
  }

  private final FakePainter painter = new FakePainter();
  private final TerrainChunks chunks = new TerrainChunks(painter, Runnable::run, 800, 600, 0);

  @Test
  void theChunksAroundTheCameraArePaintedAndDrawnBackToFront() {
    chunks.update(0, 0, TerrainLight.DEFAULT);
    List<RenderableItem> items = chunks.items();
    assertTrue(chunks.displayedCount() > 0);
    assertEquals(2 * chunks.displayedCount(), items.size(), "terrain and water for each chunk");
    // The water comes first, under everything; then the terrain, furthest row (highest y) first.
    List<RenderableItem> terrain = items.subList(items.size() / 2, items.size());
    for (int i = 1; i < terrain.size(); i++) {
      assertTrue(terrain.get(i - 1).y() >= terrain.get(i).y(), "back to front");
    }
  }

  @Test
  void eachChunkIsPlacedByTheMiddleOfItsBottomEdge() {
    chunks.update(0, 0, TerrainLight.DEFAULT);
    for (RenderableItem item : chunks.items()) {
      assertEquals(CHUNK_PX / 2, Math.floorMod(item.x(), CHUNK_PX));
      assertEquals(0, Math.floorMod(item.y(), CHUNK_PX));
      assertEquals(CHUNK_PX, item.texture().getWidth());
    }
  }

  @Test
  void chunksFarBehindTheCameraAreLetGo() {
    chunks.update(0, 0, TerrainLight.DEFAULT);
    chunks.update(50 * CHUNK_PX, 0, TerrainLight.DEFAULT);
    for (RenderableItem item : chunks.items()) {
      assertTrue(Math.abs(item.x() - 50 * CHUNK_PX) < 3 * CHUNK_PX, "only chunks near the camera");
    }
  }

  @Test
  void noticeableChangeOfLightRepaintsEveryChunk() {
    chunks.update(0, 0, TerrainLight.DEFAULT);
    int painted = painter.lights.size();
    chunks.update(0, 0, TerrainLight.NIGHT);
    chunks.update(0, 0, TerrainLight.NIGHT);
    assertEquals(2 * painted, painter.lights.size());
    assertEquals(TerrainLight.NIGHT, painter.lights.get(painter.lights.size() - 1));
  }

  @Test
  void tinyChangeOfLightIsNotWorthRepaintingFor() {
    chunks.update(0, 0, TerrainLight.DEFAULT);
    int painted = painter.lights.size();
    chunks.update(0, 0, TerrainLight.DEFAULT.overcast(0.01));
    assertEquals(painted, painter.lights.size());
    assertFalse(TerrainChunks.noticeablyDifferent(TerrainLight.DEFAULT.overcast(0.01),
        TerrainLight.DEFAULT));
  }
}
