package game.interactor.gameModel.inventorysystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.inventorysystem.ItemStack;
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
  void theSameItemsStackAndAreUsedUp() {
    Inventory inventory = new Inventory();
    inventory.put(2, "sword", 1);
    assertTrue(inventory.add("potion", 2));
    assertTrue(inventory.add("potion", 3));
    assertEquals(new ItemStack("potion", 5), inventory.getStack(0));
    assertEquals("sword", inventory.getStack(2).item());

    inventory.remove(0, 4);
    assertEquals(new ItemStack("potion", 1), inventory.getStack(0));
    inventory.remove(0, 4);
    assertTrue(inventory.getStack(0).isEmpty());
    assertEquals(InventorySystem.EMPTY_HANDS, inventory.getSelectedItem());
  }

  @Test
  void aFullInventoryTakesNoOtherItem() {
    Inventory inventory = new Inventory();
    for (int slot = 0; slot < Inventory.HOTBAR_SIZE; slot++) {
      inventory.put(slot, "sword", 1);
    }
    assertFalse(inventory.add("potion", 1));
  }

  @Test
  void aPlayerAlwaysHasAnInventory() {
    Player player = new Player("p", new TextureFactory());
    assertNotNull(player.getInventory());
    assertSame(player.getInventory(), player.getInventory());
  }
}
