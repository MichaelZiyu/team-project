package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.outputData.RenderableData;
import common.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldLoadTest {

  /** A seed whose world has trees in view of where a new player starts. */
  private static final long TREES_NEAR_START = 2L;

  /** Counts the tree pictures in a frame: trees are an odd number of blocks wide. */
  private static long trees(World world) {
    RenderableData frame = world.getSnapshot();
    return frame.layers().stream()
        .filter(layer -> !layer.screenFixed())
        .flatMap(layer -> layer.items().stream())
        .filter(item -> item.texture().getWidth() % 128 == 64
            && item.texture().getWidth() >= 192
            && item.texture().getWidth() <= 448)
        .count();
  }

  @Test
  void aLoadedWorldStillHasItsTrees() {
    TestStorage saves = new TestStorage();
    World played = new World(saves, new TextureFactory());
    played.initialize(new InitializeGameData(false, null, TREES_NEAR_START, "p"));
    long before = trees(played);
    assertTrue(before > 0, "the test world has trees in view");

    World loaded = saves.saveAndLoad("test", played);

    assertEquals(before, trees(loaded));
  }
}
