package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.robots.Mob;
import game.interactor.gameModel.entities.robots.Zombie;
import game.interactor.gameModel.scene.EntityScene;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import game.interactor.gameModel.core.GameSettings;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import common.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldMobTest {

  private static EntityScene characters(World world) throws ReflectiveOperationException {
    var scenes = World.class.getDeclaredField("sceneList");
    scenes.setAccessible(true);
    return ((List<?>) scenes.get(world)).stream()
        .filter(EntityScene.class::isInstance)
        .map(EntityScene.class::cast)
        .findFirst()
        .orElseThrow();
  }

  private static Mob findMob(World world) throws ReflectiveOperationException {
    for (Entity entity : characters(world).getEntities()) {
      if (entity instanceof Mob mob) {
        return mob;
      }
    }
    return null;
  }

  /** Counts the statistics bars, which are drawn in the last layer in the world. */
  private static int bars(World world) {
    List<RenderableData.Layer> inWorld = world.getSnapshot().layers().stream()
        .filter(layer -> !layer.screenFixed())
        .toList();
    return inWorld.get(inWorld.size() - 1).items().size();
  }

  @Test
  void anotherPlayersHpIsTheOneTheirComputerSends() throws ReflectiveOperationException {
    World world = new World(new TestStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    for (String hp : List.of("17", "0", "20")) {
      world.synchronize(new WorldState(Map.of("friend", "10.0-0.0,rest," + hp)));
      world.tick();
      Entity friend =
          characters(world).getEntities().stream()
              .filter(entity -> entity.getId().equals("friend"))
              .findFirst()
              .orElseThrow();
      assertEquals(Integer.parseInt(hp), friend.getStats().getHp());
    }
  }

  @Test
  void aVisitorsMobsAreTheHostsOnly() throws ReflectiveOperationException {
    World world = new World(new TestStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "visitor"));
    world.setVisiting(true);
    world.applySky("0.9,CLEAR");
    for (int i = 0; i < GameSettings.MOB_SPAWN_INTERVAL; i++) {
      world.tick();
    }
    assertNull(findMob(world), "the host generates them");

    world.synchronize(new WorldState(Map.of("zombie-1", "300.0-0.0,moveleft,3,ZOMBIE")));
    world.tick();
    Mob mob = findMob(world);
    assertNotNull(mob);
    assertEquals(3, mob.getStats().getHp());
    assertEquals(300, mob.getLocation()[0], "it goes only where the host says");

    world.synchronize(new WorldState());
    assertNull(findMob(world), "dead, says the host");
  }

  @Test
  void aVisitorSeesTheHostsMobJump() throws ReflectiveOperationException {
    World host = new World(new TestStorage(), new TextureFactory());
    host.initialize(new InitializeGameData(false, null, 42L, "host"));
    Zombie zombie = new Zombie("zombie-1", new TextureFactory());
    zombie.loadTexture();
    zombie.setLocation(300, 0);
    characters(host).addEntity(zombie);
    host.tick();
    double standing = zombie.getElevation();
    zombie.jump();
    for (int i = 0; i < 8; i++) {
      zombie.tick();
    }
    assertTrue(zombie.getElevation() > standing + 30, "in the air");
    Map<String, String> jumping = new HashMap<>();
    host.getMobs().getState().forEach((id, state) -> jumping.put(id, (String) state));

    World visitor = new World(new TestStorage(), new TextureFactory());
    visitor.initialize(new InitializeGameData(false, null, 42L, "visitor"));
    visitor.setVisiting(true);
    visitor.synchronize(new WorldState(jumping));
    visitor.tick();
    assertEquals(zombie.getElevation(), findMob(visitor).getElevation(), "as high as the host's");

    visitor.synchronize(new WorldState(Map.of("zombie-1", "300.0-0.0,rest,5,ZOMBIE")));
    for (int i = 0; i < 30; i++) {
      visitor.tick();
    }
    assertEquals(standing, findMob(visitor).getElevation(), "landed");
  }

  @Test
  void mobsAppearAtNightWithTheirBarsAndAreGoneOnceDead() throws ReflectiveOperationException {
    World world = new World(new TestStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    assertEquals(2, bars(world), "the player's hp and experience");

    for (int i = 0; i < GameSettings.MOB_SPAWN_INTERVAL; i++) {
      world.tick();
    }
    assertNull(findMob(world), "a new world starts in the morning");

    world.applySky("0.9,CLEAR");
    // An attempt may fall on water, or where no mobs live: it takes a few at most.
    for (int i = 0; i < 20 * GameSettings.MOB_SPAWN_INTERVAL && findMob(world) == null; i++) {
      world.tick();
    }
    Mob mob = findMob(world);
    assertNotNull(mob);
    int before = characters(world).getEntities().size();
    assertEquals(before + 1, bars(world));
    world.synchronize(new WorldState(Map.of("friend", "10.0-0.0,rest")));
    assertEquals(before + 4, bars(world), "other players have theirs too, and their ID");
    world.synchronize(new WorldState(Map.of()));

    assertEquals(1, world.getLocalState().getState().size(), "only the player");
    assertEquals(before - 1, world.getMobs().getState().size());

    mob.getStats().takeDamage(1000);
    world.tick();
    assertTrue(mob.isDead());
    // Some mobs leave others behind, as a slime does, so only this one is sure to be gone.
    assertFalse(characters(world).getEntities().contains(mob));
  }
}
