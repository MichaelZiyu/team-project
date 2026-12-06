package game.interactor.gameModel.entities.robots;

import game.interactor.gameModel.combat.DamageType;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.weather.Ground;
import game.interactor.gameModel.core.GameSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CreeperTest {

  private static final int UNTIL_DASH = GameSettings.CREEPER_STROLL_TICKS + 5;

  private Player player;
  private Creeper creeper;

  @BeforeEach
  void startWithACreeperNearThePlayer() {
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

  private static void run(int ticks, Entity... entities) {
    for (int i = 0; i < ticks; i++) {
      for (Entity entity : entities) {
        entity.tick();
      }
      InteractiveSystem.tick();
      InteractiveSystem.execute(InteractiveSystem.getCommands());
    }
  }

  private void runUntilExplosion() {
    for (int i = 0; i < 400 && !animation().equals("explode"); i++) {
      run(1, player, creeper);
    }
    assertEquals("explode", animation());
  }

  private String animation() {
    return creeper.getStateMachine().getAnimationName();
  }

  private double distance() {
    return Math.hypot(creeper.getLocation()[0] - player.getLocation()[0],
        creeper.getLocation()[1] - player.getLocation()[1]);
  }

  @Test
  void itStrollsAcrossThenDashesExplodesAndDies() {
    run(30, player, creeper);
    assertTrue(distance() >= 199, "not towards the player");
    assertTrue(Math.abs(creeper.getLocation()[1]) > 50, "across");
    run(UNTIL_DASH - 30, player, creeper);
    assertTrue(animation().startsWith("ignite"), animation());

    runUntilExplosion();
    run(2, player, creeper);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.CREEPER_DAMAGE - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp());
    assertTrue(creeper.getStats().getHp() > 0, "still exploding");
    run(60, player, creeper);
    assertEquals(0, creeper.getStats().getHp());
  }

  @Test
  void itOnlyFollowsAPlayerWhoGotAwayUntilItHasCooledDown() {
    run(10, player, creeper);
    creeper.setLocation(500, 0);
    run(2, player, creeper);
    creeper.setLocation(200, 0);
    run(GameSettings.CREEPER_COOLDOWN - 10, player, creeper);
    assertEquals(GameSettings.CREEPER_FOLLOW_DISTANCE, distance(), 10);
    assertFalse(animation().startsWith("ignite"));
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    runUntilExplosion();
  }

  @Test
  void itStrollsAsSoonAsItMeetsAPlayer() {
    creeper.setLocation(GameSettings.CREEPER_SIGHT_RANGE - 1, 0);
    // Coming closer, then the stroll: it has no need to cool down first.
    run(30 + GameSettings.CREEPER_STROLL_TICKS, player, creeper);
    assertTrue(animation().startsWith("ignite"), animation());
  }

  @Test
  void aParryCancelsTheDamageAndTheCreeperStillDies() {
    while (!animation().startsWith("ignite")) {
      run(1, player, creeper);
    }
    run(GameSettings.CREEPER_FUSE_TICKS - 5, player, creeper);
    player.raiseShield();
    runUntilExplosion();
    run(2, player, creeper);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertEquals("explode", animation(), "not stunned out of it");
    run(60, player, creeper);
    assertEquals(0, creeper.getStats().getHp());
  }

  @Test
  void theExplosionHurtsEveryoneLessTheFurtherAwayTheyAre() {
    double touching = GameSettings.PLAYER_WIDTH;
    double step = GameSettings.CREEPER_DECAY_DISTANCE;
    creeper.setLocation(0, 0);
    int[] expected = {18, 13, 8, 3, 0};
    for (int i = 0; i < expected.length; i++) {
      player.getStats().setHp(GameSettings.PLAYER_HP);
      player.setLocation(touching + (i + 0.5) * step, 0);
      creeper.strike();
      run(2);
      int taken = DamageType.PHYSICAL.against(expected[i], GameSettings.PLAYER_DEFENSE, 0);
      assertEquals(GameSettings.PLAYER_HP - taken, player.getStats().getHp(), "step " + i);
    }

    Creeper other = new Creeper("other", new TextureFactory());
    other.setLocation(-touching - 0.5 * step, 0);
    creeper.strike();
    run(2);
    assertEquals(0, other.getStats().getHp(), "mobs too");
    assertEquals(GameSettings.CREEPER_HP, creeper.getStats().getHp(), "not itself");
    double before = other.getLocation()[0];
    run(12, other);
    assertTrue(other.getLocation()[0] < before - 90, "knocked away");
  }

  @Test
  void aRunningPlayerIsFaster() {
    assertTrue(GameSettings.CREEPER_WALKING_SPEED * GameSettings.CREEPER_RUN_COEFFICIENT
        < GameSettings.PLAYER_WALKING_SPEED * GameSettings.PLAYER_RUN_COEFFICIENT);
  }
}
