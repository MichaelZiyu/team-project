package game.interactor.gamemodel.fixtures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.DamageType;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entities.robots.Zombie;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.settings.GameSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GooTest {

  /** How much one hurt by goo takes from a player. */
  private static final int HURT = DamageType.MAGIC.against(
      GameSettings.GOO_DAMAGE, GameSettings.PLAYER_DEFENSE, GameSettings.PLAYER_MAGIC_RESIST);

  private Player player;
  private Goo goo;

  @BeforeEach
  void startWithGooNearThePlayer() {
    InteractiveSystem.reset();
    player = new Player("me", new TextureFactory());
    player.setGround(Ground.FLAT);
    goo = new Goo(0, 0);
    goo.standOn(Ground.FLAT);
    InteractiveSystem.register(goo);
  }

  @AfterEach
  void forgetEverything() {
    InteractiveSystem.reset();
  }

  private void run(int ticks, Entity... entities) {
    for (int i = 0; i < ticks; i++) {
      for (Entity entity : entities) {
        entity.tick();
      }
      goo.tick();
      InteractiveSystem.tick();
    }
  }

  /** Puts the player's feet in the middle of the goo. */
  private void standInIt() {
    player.setLocation(0, 0);
  }

  private void standOutOfIt() {
    player.setLocation(300, 0);
  }

  @Test
  void itSlowsWhoeverWadesThroughIt() {
    standInIt();
    run(2, player);
    assertEquals(1 - GameSettings.GOO_SLOWDOWN, player.getStatusSpeedCoefficient(), 1e-9);
    standOutOfIt();
    run(2, player);
    assertEquals(1, player.getStatusSpeedCoefficient(), 1e-9);
  }

  @Test
  void itCoversThreeBlocksEachWay() {
    assertEquals(3 * Ground.BLOCK_PX, GameSettings.GOO_SIZE);
    double edge = 1.5 * Ground.BLOCK_PX;
    player.setLocation(edge - 2, -edge + 2); // in its corner
    run(2, player);
    assertEquals(1 - GameSettings.GOO_SLOWDOWN, player.getStatusSpeedCoefficient(), 1e-9);
    player.setLocation(edge + 2, 0);
    run(2, player);
    assertEquals(1, player.getStatusSpeedCoefficient(), 1e-9);
  }

  @Test
  void itHurtsByMagicForEverySecondSpentInIt() {
    standInIt();
    run(GameSettings.GOO_DAMAGE_TICKS - 1, player);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    run(1, player);
    assertEquals(GameSettings.PLAYER_HP - HURT, player.getStats().getHp());
  }

  @Test
  void leavingItAndComingBackCarriesOnCounting() {
    standInIt();
    run(18, player); // 0.3 seconds
    standOutOfIt();
    run(50, player);
    standInIt();
    run(GameSettings.GOO_DAMAGE_TICKS - 18 - 1, player);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp(), "not a second yet");
    run(1, player);
    assertEquals(GameSettings.PLAYER_HP - HURT, player.getStats().getHp(), "a second in all");
  }

  @Test
  void noOneCanJumpOutOfIt() {
    standInIt();
    run(2, player);
    player.jump();
    assertTrue(player.isOnGround(), "stuck");
    standOutOfIt();
    run(2, player);
    player.jump();
    assertFalse(player.isOnGround(), "out of it, they jump again");
  }

  @Test
  void jumpingOverItDoesNotCount() {
    standOutOfIt();
    run(1, player);
    player.jump();
    run(1, player);
    standInIt(); // in the air, over it
    run(1, player);
    assertFalse(player.isOnGround());
    assertEquals(1, player.getStatusSpeedCoefficient(), 1e-9, "not slowed in the air");
  }

  @Test
  void itDriesUpAfterThreeSeconds() {
    run(GameSettings.GOO_TICKS - 1);
    assertFalse(goo.isGone());
    run(1);
    assertTrue(goo.isGone());
  }

  @Test
  void itDoesNothingToMobs() {
    Zombie zombie = new Zombie("zombie", new TextureFactory());
    zombie.setGround(Ground.FLAT);
    zombie.setLocation(0, 0);
    player.setLocation(1e6, 0);
    run(GameSettings.GOO_DAMAGE_TICKS * 2, zombie);
    assertEquals(GameSettings.ZOMBIE_HP, zombie.getStats().getHp());
    assertEquals(1, zombie.getStatusSpeedCoefficient(), 1e-9);
  }
}
