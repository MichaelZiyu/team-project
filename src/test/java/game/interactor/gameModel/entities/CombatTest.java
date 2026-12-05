package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.entities.robots.Zombie;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.inventorysystem.items.Item;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.commands.HitCommand;
import game.interactor.outputData.commands.SoundCommand;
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
  void aHammerHitsHarderAndFurtherAroundInTheAir() {
    player.setGround(Ground.FLAT);
    Zombie far = zombieAt(180, 0);
    Zombie tooFar = zombieAt(220, 0);
    player.selectSlot(1);
    player.jump();
    player.attack();
    assertEquals(288, InteractiveSystem.getEffects().get(0).getTexture().getWidth());
    run(2, player);
    assertEquals(2, far.getStats().getHp());
    assertEquals(5, tooFar.getStats().getHp());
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
    Zombie elsewhere = zombieAt(300, 0);
    player.stopAttacking();
    player.stopMovingForward();
    player.stopMovingRight();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    run(60, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
    assertEquals(0, inTheWay.getStats().getHp());
    assertEquals(5, elsewhere.getStats().getHp());
  }

  /** Presses a key for a moment, and returns whom the staff is aimed at then. */
  private Object targetAfter(Runnable press, Runnable letGo) {
    press.run();
    run(2, player);
    letGo.run();
    run(2, player);
    return player.getStateMachine().getTarget();
  }

  @Test
  void aStaffLocksOntoTheNearestEnemyAheadAndFiresStraightAtIt() {
    Zombie behind = zombieAt(-100, 0);
    Zombie far = zombieAt(450, 0);
    Zombie ahead = zombieAt(300, 120);
    player.selectSlot(2);
    player.attack();
    assertSame(ahead, player.getStateMachine().getTarget());
    assertArrayEquals(player.directionTo(ahead), player.getStateMachine().getAim(), 1e-9);

    ahead.setLocation(300, 170);
    run(GameSettings.STAFF_CHARGE_TICKS, player);
    assertArrayEquals(player.directionTo(ahead), player.getStateMachine().getAim(), 1e-9);
    player.stopAttacking();
    SummonCommand fired = null;
    InteractiveSystem.tick();
    for (SystemCommand command : InteractiveSystem.getCommands()) {
      fired = command instanceof SummonCommand summon ? summon : fired;
    }
    assertNotNull(fired);
    assertArrayEquals(player.directionTo(ahead),
        new double[] {fired.directionX(), fired.directionY()}, 1e-9);
    run(60, player);
    assertEquals(0, ahead.getStats().getHp());
    assertEquals(5, behind.getStats().getHp());
    assertEquals(5, far.getStats().getHp());
  }

  @Test
  void aStaffLocksOntoPlayersTooWhileTheyLive() {
    Zombie zombie = zombieAt(300, 0);
    Player other = friendAt("other", 200, 0);
    player.selectSlot(2);
    player.attack();
    assertSame(other, player.getStateMachine().getTarget());
    other.getStats().setHp(0);
    run(1, player);
    assertSame(zombie, player.getStateMachine().getTarget());
  }

  @Test
  void whoeverAStaffWasLockedOntoCanRunOutOfItsBulletsWay() {
    Player runner = friendAt("runner", 400, 0);
    Player inTheWay = friendAt("in the way", 250, 300);
    fireStaffRight();
    runner.startMovingForward();
    runner.startRunning();
    run(80, player, runner);
    assertEquals(GameSettings.PLAYER_HP, runner.getStats().getHp(), "it flies straight on");

    runner.stopMovingForward();
    runner.setLocation(400, 0);
    fireStaffRight();
    inTheWay.setLocation(200, 0);
    run(80, player, inTheWay);
    assertEquals(GameSettings.PLAYER_HP - 7, inTheWay.getStats().getHp(), "it hits whoever is there");
  }

  @Test
  void aStaffsBulletTouchesOnlyWhatItsRoundPictureDoes() {
    double middle = player.getBox().getCenterY();
    Player passed = friendAt("passed", 300, middle + 23);
    summonBulletFlyingRight();
    assertEquals(GameSettings.PLAYER_HP, passed.getStats().getHp());
    passed.setLocation(300, middle + 21);
    summonBulletFlyingRight();
    assertEquals(GameSettings.PLAYER_HP - 7, passed.getStats().getHp());
  }

  /** Summons a bullet that flies right past everyone, and waits until it is gone. */
  private void summonBulletFlyingRight() {
    InteractiveSystem.announce(new SummonCommand(
        BulletType.ARCANE_PULSE, "me", 0, player.getBox().getCenterY(), 1, 0));
    run(80, player);
  }

  @Test
  void aStaffTurnsItsUserToAnEnemyElsewhereButNotOutOfRange() {
    Zombie above = zombieAt(20, GameSettings.STAFF_LOCK_RANGE + 5);
    player.selectSlot(2);
    player.attack();
    run(1, player);
    assertNull(player.getStateMachine().getTarget());
    assertEquals("attackright-staff", player.getStateMachine().getAnimationName());
    above.setLocation(20, 400);
    run(1, player);
    assertSame(above, player.getStateMachine().getTarget());
    assertEquals("attackup-staff", player.getStateMachine().getAnimationName());

    InteractiveSystem.unregister(above); // It died.
    player.startMovingLeft();
    run(1, player);
    assertNull(player.getStateMachine().getTarget());
    assertArrayEquals(new double[] {-1, 0}, player.getStateMachine().getAim());
  }

  @Test
  void theMovementKeysChooseAmongEnemiesWhileAStaffIsCharged() {
    Zombie right = zombieAt(200, 0);
    Zombie further = zombieAt(300, 50);
    Zombie up = zombieAt(0, 300);
    player.selectSlot(2);
    player.startMovingRight(); // Held down all along.
    player.attack();
    run(3, player);
    assertSame(right, player.getStateMachine().getTarget());
    assertSame(up, targetAfter(player::startMovingForward, player::stopMovingForward));
    assertEquals("attackup-staff", player.getStateMachine().getAnimationName());
    player.startMovingRight(); // The system repeats it.
    run(2, player);
    assertSame(up, player.getStateMachine().getTarget());
    assertSame(up, targetAfter(player::startMovingLeft, player::stopMovingLeft), "nobody there");

    player.stopMovingRight();
    assertSame(right, targetAfter(player::startMovingRight, player::stopMovingRight));
    assertSame(further, targetAfter(player::startMovingRight, player::stopMovingRight));
    assertSame(right, targetAfter(player::startMovingRight, player::stopMovingRight));
  }

  @Test
  void whoeverWalksOnAfterChargingFacesTheirWay() {
    zombieAt(-200, 0);
    player.selectSlot(2);
    player.startMovingRight();
    player.attack();
    run(3, player);
    assertEquals("attackleft-staff", player.getStateMachine().getAnimationName());
    player.stopAttacking();
    run(1, player);
    assertEquals("moveright", player.getStateMachine().getAnimationName());
  }

  private void fireStaffRight() {
    player.selectSlot(2);
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS, player);
    player.stopAttacking();
  }

  private static Player friendAt(String id, double x, double y) {
    Player friend = new Player(id, new TextureFactory());
    friend.setLocation(x, y);
    friend.setGround(Ground.FLAT);
    return friend;
  }

  @Test
  void aStaffsBulletExplodesOnTheFirstItTouches() {
    // Players, who stand still and have the hp to survive it.
    Player touched = friendAt("touched", 300, 0);
    Player near = friendAt("near", 300, 120);
    Player behind = friendAt("behind", 500, -150);
    fireStaffRight();
    while (InteractiveSystem.getEffects().isEmpty()) {
      run(1, player);
    }
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "it goes no further");
    run(60, player, touched, near, behind);
    assertEquals(GameSettings.PLAYER_HP - 7, touched.getStats().getHp(), "once");
    assertEquals(GameSettings.PLAYER_HP - 7, near.getStats().getHp());
    assertEquals(GameSettings.PLAYER_HP, behind.getStats().getHp(), "over two blocks away");
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertEquals(230, Math.hypot(near.getLocation()[0] - 300, near.getLocation()[1] - 120), 1);
    assertTrue(near.getLocation()[1] > 300, "away from the explosion");
    assertEquals(530, touched.getLocation()[0], 1);
    assertTrue(InteractiveSystem.getEffects().isEmpty());
  }

  @Test
  void aStaffsBulletThatTouchesNobodyVanishesAfterTenBlocks() {
    fireStaffRight();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    run(60, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
    assertTrue(InteractiveSystem.getEffects().isEmpty());
  }

  /** Charges the staff, keeps the charge in it, and lets go of the keys. */
  private void keepCharge() {
    player.selectSlot(2);
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS, player);
    player.transformItem();
    player.stopAttacking();
    run(2, player);
  }

  @Test
  void aChargedStaffExplodesOnTheNearestAheadWithinItsReach() {
    keepCharge();
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "kept, not fired");
    Player target = friendAt("target", 130, 0);
    Player near = friendAt("near", 130, 120);
    player.attack();
    assertEquals("attackright-chargedstaff", player.getStateMachine().getAnimationName());
    run(60, player, target, near);
    assertEquals(GameSettings.PLAYER_HP - 7, target.getStats().getHp());
    assertEquals(GameSettings.PLAYER_HP - 7, near.getStats().getHp());
    assertEquals(360, target.getLocation()[0], 1, "away from the attacker");
  }

  @Test
  void aChargedStaffKeepsItsChargeUntilItHits() {
    keepCharge();
    player.attack();
    run(60, player);
    player.stopAttacking();
    player.attack();
    assertEquals("attackright-chargedstaff", player.getStateMachine().getAnimationName(),
        "the first one hit nobody");
    player.stopAttacking();
    run(60, player);

    friendAt("target", 130, 0);
    player.attack();
    run(60, player);
    player.stopAttacking();
    player.attack();
    assertNotNull(player.getStateMachine().getAim(), "charges again");
  }

  @Test
  void onlyAStaffHeldChargedKeepsItsCharge() {
    Player friend = friendAt("friend", 900, 0);
    player.selectSlot(2);
    Item staff = player.getHeldItem();
    player.transformItem();
    player.attack();
    player.transformItem(); // Not charged yet.
    assertNotNull(player.getStateMachine().getAim(), "still charging");
    assertSame(staff.getTexture(friend), staff.getTexture(player));
    player.stopAttacking();

    keepCharge();
    assertNotSame(staff.getTexture(friend), staff.getTexture(player), "only its user's");
    player.transformItem();
    assertNotSame(staff.getTexture(friend), staff.getTexture(player), "stays charged");
  }

  @Test
  void aChargedStaffHasItsAnimationsEveryWay() {
    for (String way : List.of("up", "down", "left", "right")) {
      assertEquals(15, new TextureFactory()
          .loadTexture("textures/player/default/attack" + way + "-chargedstaff", 1, 1).getDurationTicks());
    }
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
    Zombie one = zombieAt(400, 0);
    Zombie other = zombieAt(400, 100);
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
        new SummonCommand(BulletType.ARCANE_PULSE, "me", 12.5, -3, -0.7, 0.7))) {
      assertEquals(command, SystemCommand.parse(command.format()));
      assertTrue(command.rename("me", "p2").format().contains(",p2"));
    }
    SoundCommand sound = new SoundCommand(Sound.STAFF_FIRE, Skin.DEFAULT, -12.5, 640);
    assertEquals(sound, SystemCommand.parse(sound.format()));
    assertNull(SystemCommand.parse("sound,MOO,0,0"));
    assertNull(SystemCommand.parse("hello"));
    assertNull(SystemCommand.parse("hit,me"));
    assertNull(SystemCommand.parse("status,SLEEPY,me"));
    assertNull(SystemCommand.parse("summon,DRAGON,me,0,0,1,0"));
  }
}
