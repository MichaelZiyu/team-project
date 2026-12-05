package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.entities.Player;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.WorldState;
import java.util.Map;
import common.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldAttackTest {

  /** How long the player's attack animations are, in their file names. */
  private static final int ATTACK_TICKS = 15;

  private static World newWorld() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    press(world, "+9"); // An empty slot.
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
    Map.of("w", "attackup-empty", "s", "attackdown-empty", "a", "attackleft-empty", "d", "attackright-empty")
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
      assertEquals(
          new WorldState.EntityState(start.x(), start.y(), "attackright-empty", start.hp(), start.type(), null, "empty", 0, 0, Skin.DEFAULT), me(world));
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
    assertEquals("attackright-empty", me(world).animation());
    for (int i = 0; i <= ATTACK_TICKS; i++) {
      world.tick();
    }
    assertEquals("moveleft", me(world).animation());
  }

  @Test
  void anotherPlayersAttackIsShownUntilTheirComputerSaysItIsOver() {
    Player friend = new Player("friend", new TextureFactory());
    friend.loadTexture();
    friend.show("attackup-empty");
    for (int i = 0; i < ATTACK_TICKS * 3; i++) {
      friend.tick();
    }
    assertEquals("attackup-empty", friend.getStateMachine().getAnimationName());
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
  void aWorldSavedBeforeAttacksExistedLoadsAndPlays() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(true, "fakeworld", 0, null));
    press(world, "+j");
    for (int i = 0; i < 120; i++) {
      world.tick();
      world.getSnapshot();
    }
    WorldState.EntityState player =
        WorldState.parse(
            (String) world.getLocalState().getState().values().iterator().next());
    assertEquals("rest", player.animation());
    // The save has a second player in the same place: they have come apart,
    // each of them half the way.
    assertTrue(Math.hypot(player.x(), player.y()) > 15);
  }
}
