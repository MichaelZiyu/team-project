package game.interactor.gamemodel.entities.robots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.fixtures.Fixture;
import game.interactor.gamemodel.fixtures.Goo;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CreeperTest {

  private Player player;
  private Creeper creeper;

  /** The fixtures every computer was told to put in the world. */
  private final List<Fixture> placed = new ArrayList<>();

  @BeforeEach
  void startWithCreeperNearThePlayer() {
    InteractiveSystem.reset();
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setGround(Ground.FLAT);
    creeper = new Creeper("creeper", new TextureFactory());
    creeper.loadTexture();
    creeper.setGround(Ground.FLAT);
    creeper.setLocation(200, 0);
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private void run(int ticks, Entity... entities) {
    for (int i = 0; i < ticks; i++) {
      for (Entity entity : entities) {
        entity.tick();
      }
      InteractiveSystem.tick();
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      placed.addAll(InteractiveSystem.takePlacedFixtures());
    }
  }

  private String animation() {
    return creeper.getStateMachine().getAnimationName();
  }

  @Test
  void itGoesAfterPlayerItSeesTwentyThreePercentFasterThanTheyWalk() {
    double pace = GameSettings.PLAYER_WALKING_SPEED * 1.23;
    assertEquals(pace, creeper.getStats().getWalkingSpeed(), 1e-9);
    player.setLocation(200 + GameSettings.CREEPER_SIGHT_RANGE - 10, 0);
    run(2, player, creeper); // It sees them, and sets off.
    for (int i = 0; i < 20; i++) {
      double before = creeper.getLocation()[0];
      run(1, player, creeper);
      assertEquals(pace, creeper.getLocation()[0] - before, 1e-6, "straight at them, walking");
      assertFalse(creeper.getStateMachine().isRunning());
    }
  }

  @Test
  void itWandersWhileNoPlayerIsInSight() {
    player.setLocation(0, 0);
    int across = 0;
    int towards = 0;
    for (int i = 0; i < 10000; i++) {
      creeper.setLocation(GameSettings.CREEPER_SIGHT_RANGE + 10, 0);
      run(1, creeper);
      int way = creeper.getStateMachine().getHorizontalDirection();
      across += way != 0 ? 1 : 0;
      towards += way < 0 ? 1 : 0;
    }
    assertTrue(across > 1000, "it wanders about: " + across);
    assertTrue(towards < 0.75 * across, "as much away as towards: " + towards + "/" + across);
    assertTrue(placed.isEmpty());
  }

  @Test
  void itsBoxIsAsBigAsItLooks() {
    assertEquals(creeper.getTexture().getWidth(), creeper.getWidth());
    assertEquals(creeper.getTexture().getHeight(), creeper.getHeight());
  }

  /** Puts the middle of the player's box this far right of the middle of the creeper's. */
  private void playerRightOfItsMiddle(double distance) {
    creeper.setLocation(200, 0);
    double lower = (GameSettings.CREEPER_HEIGHT - GameSettings.PLAYER_HEIGHT) / 2.0;
    player.setLocation(200 + distance, lower);
  }

  @Test
  void playerComingNearBurstsItHarmlesslyWithItsGooThereAtOnce() {
    playerRightOfItsMiddle(GameSettings.CREEPER_BURST_REACH - 1);
    run(1, creeper);
    assertEquals(Creeper.BURST, animation());
    assertEquals(1, placed.size(), "the goo is there at once");
    Goo goo = assertInstanceOf(Goo.class, placed.getFirst());
    assertEquals(200, goo.getLocation()[0], 1e-9);
    assertTrue(goo.isStoodOnBy(player), "the player is caught in it");

    run(60, player, creeper);
    assertEquals(0, creeper.getStats().getHp(), "gone once it has burst");
    assertEquals(1, placed.size(), "only once");
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp(), "bursting hurts no one");
  }

  @Test
  void playerJustOutOfReachDoesNotBurstIt() {
    playerRightOfItsMiddle(GameSettings.CREEPER_BURST_REACH + 1);
    creeper.act(player);
    assertFalse(animation().equals(Creeper.BURST));
  }
}
