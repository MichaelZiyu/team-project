package game.interactor.gamemodel.entities.robots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entitystates.KnockedBackState;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.settings.GameSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Whoever is knocked back cannot attack for a fifth of a second, afresh with every knockback. */
class KnockedBackTest {

  private Player player;
  private Zombie zombie;

  @BeforeEach
  void setUp() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setGround(Ground.FLAT);
    player.takeStartingItems();
    zombie = new Zombie("zombie", new TextureFactory());
    zombie.loadTexture();
    zombie.setGround(Ground.FLAT);
    zombie.setLocation(2000, 2000);
  }

  @AfterEach
  void tearDown() {
    InteractiveSystem.reset();
  }

  private void run(int ticks, Entity entity) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      entity.tick();
      InteractiveSystem.tick();
    }
  }

  private boolean knockedBack(Entity entity) {
    return entity.getStateMachine().getStatuses().stream()
        .anyMatch(KnockedBackState.class::isInstance);
  }

  @Test
  void aMobKnockedBackCannotAttackForAFifthOfASecondWithoutItsCooldownChanging() {
    assertEquals(12, GameSettings.KNOCKED_BACK_TICKS);
    assertTrue(zombie.canAttack());
    zombie.knockBack(100, 0);
    assertTrue(knockedBack(zombie));
    assertFalse(zombie.canAttack());
    run(GameSettings.KNOCKED_BACK_TICKS - 1, zombie);
    assertFalse(zombie.canAttack());
    run(1, zombie);
    assertTrue(zombie.canAttack(), "at once after: no cooldown of its own");
  }

  @Test
  void knockedBackAgainAndAgainItNeverAttacks() {
    for (int i = 0; i < 10; i++) {
      zombie.knockBack(-50, 0);
      run(GameSettings.KNOCKED_BACK_TICKS - 2, zombie);
      assertFalse(zombie.canAttack(), "afresh with each knockback, " + i);
    }
    run(GameSettings.KNOCKED_BACK_TICKS, zombie);
    assertTrue(zombie.canAttack());
  }

  @Test
  void aPlayerKnockedBackCannotAttackButCanRaiseTheirShield() {
    player.knockBack(0, 80);
    player.attack();
    player.stopAttacking();
    assertFalse(player.getStateMachine().getAnimationName().startsWith("attack"));
    player.raiseShield();
    assertTrue(player.isShieldRaised(), "the shield still comes up");
    assertTrue(player.isParrying());
    player.lowerShield();

    run(GameSettings.KNOCKED_BACK_TICKS, player);
    assertFalse(knockedBack(player));
    player.attack();
    assertTrue(player.getStateMachine().getAnimationName().startsWith("attack"),
        player.getStateMachine().getAnimationName());
  }

  @Test
  void standingStillIsNoKnockback() {
    zombie.knockBack(0, 0);
    assertFalse(knockedBack(zombie));
  }
}
