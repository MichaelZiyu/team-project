package game.interactor.gameModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import org.junit.jupiter.api.Test;

class InventoryTest {

  @Test
  void startsOnTheFirstSlot() {
    assertEquals(0, new Inventory().getSelectedSlot());
  }

  @Test
  void selectsEachSlot() {
    Inventory inventory = new Inventory();
    for (int slot = 0; slot < Inventory.HOTBAR_SIZE; slot++) {
      inventory.selectSlot(slot);
      assertEquals(slot, inventory.getSelectedSlot());
    }
  }

  @Test
  void ignoresSlotsOutsideTheBar() {
    Inventory inventory = new Inventory();
    inventory.selectSlot(4);
    inventory.selectSlot(-1);
    inventory.selectSlot(Inventory.HOTBAR_SIZE);
    assertEquals(4, inventory.getSelectedSlot());
  }

  @Test
  void aPlayerAlwaysHasAnInventory() {
    Player player = new Player("p", new TextureFactory());
    assertNotNull(player.getInventory());
    assertSame(player.getInventory(), player.getInventory());
  }
}
