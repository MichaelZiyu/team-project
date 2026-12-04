package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.entities.robots.Zombie;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.outputData.commands.StatusCommand;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.outputData.commands.SystemCommand;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Weapons, potions, the shield and being stunned. Slots: sword, hammer, staff, potions. */
class CombatTest {

  private Player player;

  @BeforeEach
  void startWithTheStartingItems() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.takeStartingItems();
    player.startMovingRight();
    player.stopMovingRight();
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private static Zombie zombieAt(double x, double y) {
    Zombie zombie = new Zombie("zombie at " + x + " " + y, new TextureFactory());
    zombie.setLocation(x, y);
    zombie.setGround(Ground.FLAT);
    return zombie;
  }

  private static void run(int ticks, Entity... entities) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      for (Entity entity : entities) {
        entity.tick();
      }
      InteractiveSystem.tick();
    }
  }

  private void hitPlayer(String attacker, int damage) {
    InteractiveSystem.execute(List.of(new HitCommand("me", attacker, damage, 0, 0, false)));
  }

  @Test
  void aSwordReachesABlockFurtherAndTakesFourHp() {
    Zombie zombie = zombieAt(150, 0);
    player.selectSlot(8);
    player.attack();
    run(20, player);
    assertEquals(5, zombie.getStats().getHp(), "bare hands do not reach it");
    player.stopAttacking();

    zombie.setLocation(150, 0);
    player.selectSlot(0);
    player.attack();
    assertEquals("attackright-sword", player.getStateMachine().getAnimationName());
    run(2, player);
    assertEquals(1, zombie.getStats().getHp());
  }

  @Test
  void aHammerSplashesEveryoneAroundAndThrowsMobsIntoTheAir() {
    Zombie ahead = zombieAt(100, 0);
    Zombie behind = zombieAt(-30, 0);
    Zombie far = zombieAt(200, 0);
    player.selectSlot(1);
    player.attack();
    assertEquals(1, InteractiveSystem.getEffects().size());
    run(2, player);
    assertEquals(3, ahead.getStats().getHp());
    assertEquals(3, behind.getStats().getHp());
    assertEquals(5, far.getStats().getHp());
    ahead.tick();
    behind.tick();
    assertTrue(ahead.getElevation() > 0);
    assertTrue(ahead.getLocation()[0] > 100);
    assertTrue(behind.getLocation()[0] < -30, "away from the player");
    run(60, player);
    assertTrue(InteractiveSystem.getEffects().isEmpty());
  }

  @Test
  void aStaffIsAimedWhileChargedAndFiresOnceLetGoOf() {
    player.selectSlot(2);
    player.attack();
    player.startMovingForward();
    player.startMovingRight();
    run(GameSettings.STAFF_CHARGE_TICKS - 1, player);
    assertEquals("attackright-staff", player.getStateMachine().getAnimationName());
    run(1, player);
    assertEquals("chargedright-staff", player.getStateMachine().getAnimationName());
    assertEquals(0, player.getLocation()[0], "charging stands still");
    assertEquals(0, player.getLocation()[1]);
    assertTrue(InteractiveSystem.getBullets().isEmpty());

    Zombie inTheWay = zombieAt(200, 200);
    Zombie behindIt = zombieAt(300, 300);
    Zombie elsewhere = zombieAt(300, 0);
    player.stopAttacking();
    player.stopMovingForward();
    player.stopMovingRight();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    run(60, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "gone after ten blocks");
    assertEquals(0, inTheWay.getStats().getHp());
    assertEquals(0, behindIt.getStats().getHp());
    assertEquals(5, elsewhere.getStats().getHp());
  }

  @Test
  void aStaffLetGoOfTooEarlyDoesNotFire() {
    player.selectSlot(2);
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS - 1, player);
    player.stopAttacking();
    assertFalse(player.getStateMachine().isBusy());
    run(2, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
  }

  @Test
  void choosingAnotherItemCancelsTheCharge() {
    player.selectSlot(2);
    player.attack();
    player.selectSlot(0);
    assertNull(player.getStateMachine().getAim());
    player.stopAttacking();
    run(2, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
  }

  @Test
  void aPotionIsUsedUpOncePerPress() {
    player.getStats().setHp(5);
    player.selectSlot(3);
    for (int i = 0; i < 100; i++) {
      player.attack(); // The key is held down, so the system repeats it.
      run(1, player);
    }
    assertEquals(13, player.getStats().getHp());
    assertEquals(GameSettings.STARTING_POTIONS - 1, player.getInventory().getStack(3).count());
    player.getStats().setHp(GameSettings.PLAYER_HP);
    player.stopAttacking();
    player.attack();
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertEquals(GameSettings.STARTING_POTIONS - 2, player.getInventory().getStack(3).count());
  }

  @Test
  void aNewlyRaisedShieldStunsEveryoneWhoAttacks() {
    Zombie one = zombieAt(500, 0);
    Zombie other = zombieAt(500, 100);
    player.raiseShield();
    hitPlayer(one.getId(), 3);
    hitPlayer(other.getId(), 3);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    run(2, player);
    for (Zombie zombie : List.of(one, other)) {
      assertFalse(zombie.getStateMachine().canAct());
      double[] before = zombie.getLocation().clone();
      run(GameSettings.STUN_TICKS / 2, zombie);
      assertEquals(before[0], zombie.getLocation()[0], "stunned");
      run(GameSettings.STUN_TICKS, zombie);
      assertTrue(zombie.getStateMachine().canAct());
      assertTrue(zombie.getLocation()[0] < before[0], "walking again");
    }
  }

  @Test
  void aShieldThenTakesFortyPercentUntilItGetsTooHeavy() {
    player.raiseShield();
    player.startMovingRight();
    run(GameSettings.PARRY_TICKS + 1, player);
    hitPlayer("someone", 10);
    assertEquals(GameSettings.PLAYER_HP - 6, player.getStats().getHp());
    for (int i = 0; i < 5; i++) {
      hitPlayer("someone", 1);
    }
    assertEquals(GameSettings.PLAYER_HP - 9, player.getStats().getHp(), "fractions add up");
    assertEquals("shieldright", player.getStateMachine().getAnimationName());
    assertEquals(0, player.getLocation()[0]);

    run(GameSettings.SHIELD_TICKS + 2, player);
    player.raiseShield(); // Still the same press.
    assertEquals("moveright", player.getStateMachine().getAnimationName());
    player.lowerShield();
    player.raiseShield();
    assertEquals("moveright", player.getStateMachine().getAnimationName(), "too soon");
    player.lowerShield();
    run(GameSettings.SHIELD_COOLDOWN, player);
    player.raiseShield();
    assertEquals("shieldright", player.getStateMachine().getAnimationName());
  }

  @Test
  void attackingLowersTheShieldWhichThenHasToCoolDown() {
    player.raiseShield();
    player.attack();
    assertEquals("attackright-sword", player.getStateMachine().getAnimationName());
    assertFalse(player.isParrying());
    player.lowerShield();
    run(30, player);
    player.raiseShield();
    assertEquals("rest", player.getStateMachine().getAnimationName());
  }

  @Test
  void aStunnedPlayerCanDoNothing() {
    player.getStats().setHp(5);
    player.selectSlot(3);
    player.addStatus(StatusType.STUN.create());
    player.startMovingRight();
    player.attack();
    player.raiseShield();
    player.jump();
    run(10, player);
    assertEquals(5, player.getStats().getHp());
    assertEquals(0, player.getLocation()[0]);
    assertEquals("rest", player.getStateMachine().getAnimationName());
  }

  @Test
  void commandsReadBackAndNameThePlayerAsTheServerDoes() {
    for (SystemCommand command : List.of(
        new HitCommand("me", "zombie-1", 4, -72.0, 0.5, true),
        new StatusCommand(StatusType.STUN, "me"),
        new SummonCommand(BulletType.ARCANE_PULSE, "me", -0.7, 0.7))) {
      assertEquals(command, SystemCommand.parse(command.format()));
      assertTrue(command.rename("me", "p2").format().contains(",p2"));
    }
    assertNull(SystemCommand.parse("hello"));
    assertNull(SystemCommand.parse("hit,me"));
    assertNull(SystemCommand.parse("status,SLEEPY,me"));
    assertNull(SystemCommand.parse("summon,DRAGON,me,1,0"));
  }
}
