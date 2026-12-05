package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import common.InitializeGameData;
import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.systems.inventorysystem.Wielding;
import game.interactor.inputData.PlayerCommand;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The keys that choose items: Q and E take up the ranged and the melee weapon, and with one of
 * them held a number key picks that kind's weapon; alone, a number key uses its hotbar slot.
 */
class WorldHotbarTest {

  private static World newWorld() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    return world;
  }

  private static void press(World world, String... keys) {
    for (String key : keys) {
      world.handlePlayerCommand(PlayerCommand.getCommand(key));
    }
  }

  private static Player player(World world) {
    return world.getLocalPlayer();
  }

  private static String held(World world) {
    return player(world).getHeldItem().getName();
  }

  @Test
  void aPlayerStartsWithTheMeleeWeaponInHandAndPotionsInTheFirstSlot() {
    World world = newWorld();
    assertEquals(new Wielding("spear", "sword", WeaponKind.MELEE), player(world).getWielding());
    Inventory inventory = world.getPlayerInventory();
    assertEquals("potion", inventory.getStack(0).item());
    for (int slot = 1; slot < Inventory.HOTBAR_SIZE; slot++) {
      assertTrue(inventory.getStack(slot).isEmpty(), "no weapon in the hotbar");
    }
  }

  @Test
  void qTakesUpTheRangedWeaponAndETheMeleeOne() {
    World world = newWorld();
    press(world, "+q", "-q");
    assertEquals("spear", held(world));
    press(world, "+e", "-e");
    assertEquals("sword", held(world));
  }

  @Test
  void pressedAgainWithItsKindInHandQOrETakesUpTheNextOfThatKindRoundAndRound() {
    World world = newWorld();
    for (String weapon : new String[] {"hammer", "moonlightsword", "sword", "hammer"}) {
      press(world, "+e", "-e");
      assertEquals(weapon, held(world));
    }
    press(world, "+q", "-q");
    assertEquals("spear", held(world), "first it only switches to the ranged one");
    for (String weapon : new String[] {"staff", "spear"}) {
      press(world, "+q", "-q");
      assertEquals(weapon, held(world));
    }
    press(world, "+e", "-e");
    assertEquals("hammer", held(world), "the melee one it left");
  }

  @Test
  void aNumberKeyWithQOrEHeldPicksThatKindsWeaponOfItsNumber() {
    World world = newWorld();
    press(world, "+q", "+2", "-2", "-q");
    assertEquals("staff", held(world));
    press(world, "+e", "+3", "-3", "-e");
    assertEquals("moonlightsword", held(world));
    assertEquals(new Wielding("staff", "moonlightsword", WeaponKind.MELEE),
        player(world).getWielding(), "each kind keeps the one picked");
    press(world, "+q", "-q");
    assertEquals("staff", held(world));
  }

  @Test
  void aNumberOutOfTheRackIsLikeQAlone() {
    World world = newWorld();
    press(world, "+q", "+9", "-9", "-q");
    assertEquals("spear", held(world));
  }

  @Test
  void aNumberKeyAloneUsesItsSlotLeavingTheWeaponInHand() {
    World world = newWorld();
    player(world).getStats().setHp(5);
    press(world, "+1", "-1");
    assertEquals(5 + GameSettings.POTION_HEALING, player(world).getStats().getHp());
    assertEquals(GameSettings.STARTING_POTIONS - 1, world.getPlayerInventory().getStack(0).count());
    assertEquals("sword", held(world));
    press(world, "+5");
    assertEquals("sword", held(world), "an empty slot does nothing");
  }

  @Test
  void otherKeysChangeNothing() {
    World world = newWorld();
    press(world, "+0", "-3", "+q", "-q", "+0");
    assertEquals("spear", held(world));
    assertEquals(GameSettings.STARTING_POTIONS, world.getPlayerInventory().getStack(0).count());
  }

  @Test
  void theHotbarIsDrawnOverEverything() {
    World world = newWorld();
    List<RenderableData.Layer> layers = world.getSnapshot().layers();
    RenderableData.Layer top = layers.get(layers.size() - 1);
    assertTrue(top.screenFixed());
    assertEquals(362, top.items().get(0).texture().getWidth(), "the bar");
  }

  @Test
  void aSavedWorldKeepsItsWeapons(@TempDir Path saves) {
    World world = newWorld();
    press(world, "+q", "+2", "-2", "-q");
    new GameStorage(saves).saveGame("hotbar", world);

    World loaded = new World(new GameStorage(saves), new TextureFactory());
    loaded.initialize(new InitializeGameData(true, "hotbar", 0, null));
    assertEquals(new Wielding("staff", "sword", WeaponKind.RANGED), player(loaded).getWielding());
    assertEquals(1, loaded.getSnapshot().layers().stream()
        .filter(layer -> layer.items().stream().anyMatch(item -> item.texture().getWidth() == 362))
        .count(), "one hotbar, not two");
  }

  @Test
  void anOldSaveGetsAHotbarAndTheWeapons(@TempDir Path saves) throws Exception {
    Files.copy(Path.of("src/main/resources/saves/fakeworld.dat"), saves.resolve("old.dat"));
    World loaded = new World(new GameStorage(saves), new TextureFactory());
    loaded.initialize(new InitializeGameData(true, "old", 0, null));
    assertNotNull(loaded.getHotbar());
    assertEquals(new Wielding("spear", "sword", WeaponKind.MELEE), player(loaded).getWielding());
  }
}
