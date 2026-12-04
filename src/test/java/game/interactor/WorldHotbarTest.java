package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.inputData.PlayerCommand;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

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
}
