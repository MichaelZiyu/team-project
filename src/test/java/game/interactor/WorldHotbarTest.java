package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.inputData.PlayerCommand;
import game.interactor.outputData.RenderableData;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldHotbarTest {

  private static World newWorld() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    return world;
  }

  private static void press(World world, String key) {
    world.handlePlayerCommand(PlayerCommand.getCommand(key));
  }

  @Test
  void eachNumberKeySelectsItsSlot() {
    World world = newWorld();
    for (int key = 1; key <= 9; key++) {
      press(world, "+" + key);
      assertEquals(key - 1, world.getPlayerInventory().getSelectedSlot());
    }
  }

  @Test
  void otherKeysLeaveTheSlot() {
    World world = newWorld();
    press(world, "+5");
    press(world, "+0");
    press(world, "-3");
    assertEquals(4, world.getPlayerInventory().getSelectedSlot());
  }

  /** The frame over the selected slot: the last thing drawn. */
  private static RenderableData.RenderableItem selectedFrame(World world) {
    List<RenderableData.Layer> layers = world.getSnapshot().layers();
    RenderableData.Layer top = layers.get(layers.size() - 1);
    assertTrue(top.screenFixed(), "the hotbar is drawn over everything");
    return top.items().get(top.items().size() - 1);
  }

  @Test
  void theHotbarIsDrawnOverEverything() {
    World world = newWorld();
    int first = selectedFrame(world).x();
    press(world, "+2");
    assertEquals(first + 40, selectedFrame(world).x());
  }

  @Test
  void aSavedWorldKeepsItsSlot(@TempDir Path saves) {
    World world = newWorld();
    press(world, "+7");
    new GameStorage(saves).saveGame("hotbar", world);

    World loaded = new World(new GameStorage(saves), new TextureFactory());
    loaded.initialize(new InitializeGameData(true, "hotbar", 0, null));
    assertEquals(6, loaded.getPlayerInventory().getSelectedSlot());
    assertEquals(1, loaded.getSnapshot().layers().stream()
        .filter(layer -> layer.items().stream().anyMatch(item -> item.texture().getWidth() == 362))
        .count(), "one hotbar, not two");
  }

  @Test
  void anOldSaveGetsAHotbar(@TempDir Path saves) throws Exception {
    Files.copy(Path.of("src/main/resources/saves/fakeworld.dat"), saves.resolve("old.dat"));
    World loaded = new World(new GameStorage(saves), new TextureFactory());
    loaded.initialize(new InitializeGameData(true, "old", 0, null));
    assertNotNull(loaded.getHotbar());
    assertEquals(0, loaded.getPlayerInventory().getSelectedSlot());
    assertEquals(selectedFrame(newWorld()).x(), selectedFrame(loaded).x());
  }
}
