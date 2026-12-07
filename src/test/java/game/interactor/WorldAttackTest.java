package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import common.InitializeGameData;
import game.TestStorage;
import game.WorldGenerator;
import game.data.TextureFactory;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.entities.Player;
import game.interactor.inputdata.PlayerCommand;
import game.interactor.inputdata.WorldState;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorldAttackTest {

  /** How long the player's sword attack animations are, in their file names. */
  private static final int ATTACK_TICKS = 15;

  private static World newWorld() {
    World world = new World(new TestStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    return world;
  }

  private static void press(World world, String key) {
    world.handlePlayerCommand(PlayerCommand.getCommand(key));
  }

  private static WorldState.EntityState me(World world) {
    return WorldState.parse((String) world.getLocalState().getState().get("me"));
  }

  @Test
  void thePlayerAttacksTheWayTheyFace() {
    Map.of("w", "attackup-sword", "s", "attackdown-sword", "a", "attackleft-sword", "d",
        "attackright-sword")
        .forEach(
            (key, animation) -> {
              World world = newWorld();
              press(world, "+" + key);
              press(world, "-" + key);
              press(world, "+j");
              assertEquals(animation, me(world).animation());
            });
  }

  @Test
  void thePlayerStandsStillWhileAttackingThenWalksOn() {
    World world = newWorld();
    press(world, "+d");
    world.tick();
    world.tick();
    WorldState.EntityState start = me(world);
    assertTrue(start.x() > 0, "walking");

    press(world, "+j");
    for (int i = 0; i < ATTACK_TICKS; i++) {
      world.tick();
      press(world, "+j"); // Attacking again has to wait.
      WorldState.EntityState now = me(world);
      assertEquals(
          new WorldState.EntityState(start.x(), start.y(), "attackright-sword", start.hp(),
          start.type(), null, start.wielding(), 0, 0, Skin.DEFAULT, null, now.cooldown()), now);
      assertTrue(now.cooldown() > 0, "the sword cools down");
    }
    world.tick();
    assertEquals("moveright", me(world).animation());
    world.tick();
    assertTrue(me(world).x() > start.x(), "the key is still held");
  }

  @Test
  void keysPressedAndReleasedDuringAnAttackCountAfterIt() {
    World world = newWorld();
    press(world, "+d");
    press(world, "+j");
    press(world, "-d");
    press(world, "+a");
    assertEquals("attackright-sword", me(world).animation());
    for (int i = 0; i <= ATTACK_TICKS; i++) {
      world.tick();
    }
    assertEquals("moveleft", me(world).animation());
  }

  @Test
  void anotherPlayersAttackIsShownUntilTheirComputerSaysItIsOver() {
    Player friend = new Player("friend", new TextureFactory());
    friend.loadTexture();
    friend.show("attackup-sword");
    for (int i = 0; i < ATTACK_TICKS * 3; i++) {
      friend.tick();
    }
    assertEquals("attackup-sword", friend.getStateMachine().getAnimationName());
    friend.show("moveleft");
    assertEquals("moveleft", friend.getStateMachine().getAnimationName());
  }

  @Test
  void anotherPlayerPushesThisOneOnlyWhileTheyAreInTheWorld() {
    World world = newWorld();
    WorldState friend = new WorldState(Map.of("p2", "10.0-0.0,rest"));
    world.synchronize(friend);
    world.tick();
    world.tick();
    double pushed = me(world).x();
    assertTrue(pushed < 0);

    world.synchronize(new WorldState(Map.of()));
    world.tick(); // The last push.
    double left = me(world).x();
    world.tick();
    assertEquals(left, me(world).x());
  }

  @Test
  void savedWorldWithTwoPlayersInOnePlaceLoadsAndPlays() {
    TestStorage saves = new TestStorage();
    World world = saves.saveAndLoad("two", WorldGenerator.generate(saves));
    press(world, "+j");
    for (int i = 0; i < 120; i++) {
      world.tick();
      world.getSnapshot();
    }
    WorldState.EntityState player =
        WorldState.parse(
            (String) world.getLocalState().getState().values().iterator().next());
    assertEquals("rest", player.animation());
    // The world has a second player in the same place: they have come apart,
    // each of them half the way.
    assertTrue(Math.hypot(player.x(), player.y()) > 15);
  }
}
