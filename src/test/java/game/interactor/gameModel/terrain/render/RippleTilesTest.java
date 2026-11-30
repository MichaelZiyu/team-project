package game.interactor.gameModel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.outputData.RenderableData.RenderableItem;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class RippleTilesTest {

  private static final int TILE = WaterRipples.TILE_PX;

  private static RippleTiles ready() {
    WaterRipples.shared().join();
    return new RippleTiles(800, 600, WaterRipples.shared());
  }

  @Test
  void nothingShowsUntilTheRipplesAreWorkedOut() {
    RippleTiles tiles = new RippleTiles(800, 600, new CompletableFuture<>());
    assertTrue(tiles.around(0, 0, 0).isEmpty());
  }

  @Test
  void theTilesCoverTheViewWithAMarginOnTheWorldsGrid() {
    List<RenderableItem> items = ready().around(1000.4, -250.6, 0);
    int left = Integer.MAX_VALUE;
    int right = Integer.MIN_VALUE;
    int bottom = Integer.MAX_VALUE;
    int top = Integer.MIN_VALUE;
    for (RenderableItem item : items) {
      assertEquals(0, Math.floorMod(item.x() - TILE / 2, TILE), "on the grid");
      assertEquals(0, Math.floorMod(item.y(), TILE), "on the grid");
      left = Math.min(left, item.x() - TILE / 2);
      right = Math.max(right, item.x() + TILE / 2);
      bottom = Math.min(bottom, item.y());
      top = Math.max(top, item.y() + TILE);
    }
    assertTrue(left <= 1000.4 - 400 - RippleTiles.MARGIN_PX);
    assertTrue(right >= 1000.4 + 400 + RippleTiles.MARGIN_PX);
    assertTrue(bottom <= -250.6 - 300 - RippleTiles.MARGIN_PX);
    assertTrue(top >= -250.6 + 300 + RippleTiles.MARGIN_PX);
  }

  @Test
  void everyTileShowsTheSameFrameWhichMovesOnWithTime() {
    RippleTiles tiles = ready();
    List<RenderableItem> now = tiles.around(0, 0, 0);
    for (RenderableItem item : now) {
      assertSame(now.get(0).texture(), item.texture());
    }
    double later = WaterRipples.LOOP_SECONDS / 4;
    assertNotSame(now.get(0).texture(), tiles.around(0, 0, later).get(0).texture());
    assertSame(
        now.get(0).texture(),
        tiles.around(0, 0, WaterRipples.LOOP_SECONDS).get(0).texture(),
        "the loop starts over");
  }
}
