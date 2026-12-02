package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GamePersistenceBoundary;
import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.outputData.RenderableData;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldLoadTest {

  /** A seed whose world has trees in view of where a new player starts. */
  private static final long TREES_NEAR_START = 2L;

  /** Keeps one saved world in memory, the way a save file would. */
  private static final class MemorySave implements GamePersistenceBoundary {
    private byte[] bytes;

    @Override
    public World loadGame(String filename) {
      try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
        return (World) in.readObject();
      } catch (IOException | ClassNotFoundException e) {
        throw new IllegalStateException(e);
      }
    }

    @Override
    public void saveGame(String filename, World world) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (ObjectOutputStream objects = new ObjectOutputStream(out)) {
        objects.writeObject(world);
      } catch (IOException e) {
        throw new IllegalStateException(e);
      }
      bytes = out.toByteArray();
    }
  }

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
    MemorySave save = new MemorySave();
    World played = new World(new GameStorage(), new TextureFactory());
    played.initialize(new InitializeGameData(false, null, TREES_NEAR_START, "p"));
    long before = trees(played);
    assertTrue(before > 0, "the test world has trees in view");
    save.saveGame("test", played);

    World loaded = new World(save, new TextureFactory());
    loaded.initialize(new InitializeGameData(true, "test", 0, null));

    assertEquals(before, trees(loaded));
  }
}
