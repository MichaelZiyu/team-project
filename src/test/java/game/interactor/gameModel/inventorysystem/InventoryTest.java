package game.interactor.gamemodel.inventorysystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.systems.inventorysystem.Arsenal;
import game.interactor.gamemodel.systems.inventorysystem.Inventory;
import game.interactor.gamemodel.systems.inventorysystem.InventorySystem;
import game.interactor.gamemodel.systems.inventorysystem.ItemStack;
import game.interactor.gamemodel.systems.inventorysystem.WeaponRack;
import game.interactor.gamemodel.systems.inventorysystem.Wielding;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventoryTest {

  @Test
  void packingMovesTheItemsToTheFirstSlotsInOrder() {
    Inventory inventory = new Inventory();
    inventory.put(3, "potion", 2);
    inventory.put(6, "sword", 1);
    inventory.pack();
    assertEquals(new ItemStack("potion", 2), inventory.getStack(0));
    assertEquals("sword", inventory.getStack(1).item());
    assertTrue(inventory.getStack(6).isEmpty());
  }

  @Test
  void slotOutsideTheBarIsEmpty() {
    assertTrue(new Inventory().getStack(Inventory.HOTBAR_SIZE).isEmpty());
    assertTrue(new Inventory().getStack(-1).isEmpty());
  }

  @Test
  void rackKeepsItsChoiceWhenAskedForWeaponItDoesNotHave() {
    WeaponRack rack = new WeaponRack();
    assertNull(rack.getChosen());
    rack.add("sword");
    rack.add("hammer");
    rack.add("sword");
    assertEquals(List.of("sword", "hammer"), rack.getWeapons());
    assertTrue(rack.choose(1));
    assertFalse(rack.choose(2));
    assertFalse(rack.choose(-1));
    assertEquals("hammer", rack.getChosen());
  }

  @Test
  void anArsenalTakesUpEitherKindAndCarriesBareHandsForAnEmptyRack() {
    Arsenal arsenal = new Arsenal();
    arsenal.getRack(WeaponKind.MELEE).add("sword");
    assertEquals(new Wielding(InventorySystem.EMPTY_HANDS, "sword", WeaponKind.MELEE),
        arsenal.getWielding());
    arsenal.takeUp(WeaponKind.RANGED, 3);
    assertEquals(InventorySystem.EMPTY_HANDS, arsenal.getWielding().held());
  }

  @Test
  void anOldInventoryHasItsWeaponsMovedToTheRacksAndItsPotionsToTheFront() {
    Inventory inventory = new Inventory();
    inventory.put(0, "sword", 1);
    inventory.put(2, "staff", 1);
    inventory.put(3, "potion", 4);
    Arsenal arsenal = new Arsenal();
    InventorySystem.giveStartingItems(inventory, arsenal);
    assertEquals(new ItemStack("potion", 4), inventory.getStack(0));
    assertTrue(inventory.getStack(1).isEmpty());
    assertEquals(List.of("sword", "hammer", "moonlightsword"),
        arsenal.getRack(WeaponKind.MELEE).getWeapons());
    assertEquals(List.of("spear", "staff", "electrobow"),
        arsenal.getRack(WeaponKind.RANGED).getWeapons());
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
  }

  @Test
  void fullInventoryTakesNoOtherItem() {
    Inventory inventory = new Inventory();
    for (int slot = 0; slot < Inventory.HOTBAR_SIZE; slot++) {
      inventory.put(slot, "sword", 1);
    }
    assertFalse(inventory.add("potion", 1));
  }

  @Test
  void playerAlwaysHasAnInventory() {
    Player player = new Player("p", new TextureFactory());
    assertNotNull(player.getInventory());
    assertSame(player.getInventory(), player.getInventory());
  }
}
