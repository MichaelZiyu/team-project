package game.interactor.gamemodel.entities;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.DamageType;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.bullets.Bullet;
import game.interactor.gamemodel.bullets.BulletType;
import game.interactor.gamemodel.entities.robots.Bat;
import game.interactor.gamemodel.entities.robots.Zombie;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.items.Item;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.commands.CutCommand;
import game.interactor.outputdata.commands.HitCommand;
import game.interactor.outputdata.commands.SoundCommand;
import game.interactor.outputdata.commands.StatusCommand;
import game.interactor.outputdata.commands.SummonCommand;
import game.interactor.outputdata.commands.SystemCommand;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Weapons, potions, the shield and being stunned. A player starts with a sword, a hammer and a
 * moonlight sword at hand to strike close by, a spear and a staff to reach far, and potions.
 */
class CombatTest {

  /** The hotbar slot of the potions a player starts with. */
  private static final int POTION_SLOT = 0;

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

  /** Takes up one of the weapons a player starts with, by name. */
  private void take(String weapon) {
    for (WeaponKind kind : WeaponKind.values()) {
      int index = player.getArsenal().getRack(kind).getWeapons().indexOf(weapon);
      if (index >= 0) {
        player.takeUp(kind, index);
        return;
      }
    }
    throw new AssertionError("no " + weapon);
  }

  /** Smashes down with a hammer from a jump, which throws the player up again. */
  private void bounceOffHammer() {
    player.setGround(Ground.FLAT);
    take("hammer");
    player.jump();
    run(4, player);
    player.attack();
    player.stopAttacking();
    run(1, player);
    assertTrue(player.isBouncing());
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
  void swordSlashesOnlyTheNearestInFanAheadForSixHp() {
    final Zombie zombie = zombieAt(150, -2000);
    Player bare = new Player("bare", new TextureFactory());
    bare.loadTexture();
    bare.setLocation(0, -2000);
    bare.setGround(Ground.FLAT);
    bare.startMovingRight();
    bare.stopMovingRight();
    bare.attack();
    run(20, bare);
    assertEquals(GameSettings.ZOMBIE_HP, zombie.getStats().getHp(), "bare hands do not reach it");
    InteractiveSystem.unregister(bare);
    InteractiveSystem.unregister(zombie);

    final Player aside = friendAt("aside", 90, 70);
    final Player further = friendAt("further", 170, 0);
    final Player above = friendAt("above", 0, 130);
    take("sword");
    player.attack();
    assertEquals("attackright-sword", player.getStateMachine().getAnimationName());
    assertEquals(1, InteractiveSystem.getEffects().size(), "the slash is seen");
    run(2, player);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.SWORD_DAMAGE - GameSettings.PLAYER_DEFENSE),
        aside.getStats().getHp(), "aside, within the fan");
    assertEquals(GameSettings.PLAYER_HP, further.getStats().getHp(), "one at a time");
    assertEquals(GameSettings.PLAYER_HP, above.getStats().getHp(), "out of the fan");

    player.stopAttacking();
    run(30, player);
    InteractiveSystem.unregister(aside);
    player.attack();
    run(2, player);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.SWORD_DAMAGE - GameSettings.PLAYER_DEFENSE),
        further.getStats().getHp(), "over two blocks ahead");
    assertEquals(GameSettings.PLAYER_HP, above.getStats().getHp());
  }

  @Test
  void swordSlashesAslantTheWayTheMovementKeysHeldPoint() {
    final Player steep = friendAt("steep", 25, 140);
    take("sword");
    player.attack();
    run(2, player);
    assertEquals(GameSettings.PLAYER_HP, steep.getStats().getHp(), "straight right misses it");
    player.stopAttacking();
    run(30, player);

    player.setLocation(0, 0);
    player.startMovingForward();
    player.startMovingRight();
    player.attack();
    run(2, player);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.SWORD_DAMAGE - GameSettings.PLAYER_DEFENSE),
        steep.getStats().getHp(), "up and right reaches it");
  }

  @Test
  void playerInTheAirIsOutOfReachOfBlowsButNotOfBullets() {
    Player jumping = friendAt("jumping", 100, 0);
    jumping.jump();
    jumping.tick();
    take("sword");
    player.attack();
    run(2, player);
    assertEquals(GameSettings.PLAYER_HP, jumping.getStats().getHp(), "a blow misses");
    InteractiveSystem.announce(new SummonCommand(BulletType.DARK_BOLT, "me",
        0, jumping.getSeenBox().getCenterY(), 1, 0));
    run(30, player);
    assertEquals(GameSettings.PLAYER_HP - GameSettings.SHADOW_MAGE_ATTACK,
        jumping.getStats().getHp(), "a bullet hits");
  }

  @Test
  void swordStrikesDownBulletFlyingAtItsUserBeforeAnyoneFurther() {
    Zombie shooter = zombieAt(600, 0);
    final Zombie further = zombieAt(140, 0);
    InteractiveSystem.announce(new SummonCommand(BulletType.DARK_BOLT, shooter.getId(),
        100, player.getBox().getCenterY(), -1, 0));
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    take("sword");
    player.attack();
    run(30, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "struck down");
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, further.getStats().getHp(),
        "the sword hits one thing at a time");
    assertEquals(GameSettings.ZOMBIE_HP, shooter.getStats().getHp());

    player.stopAttacking();
    player.attack();
    run(2, player);
    assertEquals(GameSettings.ZOMBIE_HP - (GameSettings.SWORD_DAMAGE - GameSettings.ZOMBIE_DEFENSE),
        further.getStats().getHp());
  }

  @Test
  void bulletFliesFlatAcrossThePictureAndHitsWhereItsTargetIsSeen() {
    Player high = friendAt("high", 300, 0);
    high.jump();
    for (int i = 0; i < 8; i++) {
      high.tick();
    }
    assertTrue(high.getElevation() > 30, "in the air");
    final double seen = high.getSeenBox().getCenterY();
    InteractiveSystem.announce(new SummonCommand(BulletType.DARK_BOLT, "me",
        0, high.getSeenBox().getMinY() - GameSettings.DARK_BOLT_TOUCH_RADIUS - 1, 1, 0));
    run(80, player);
    assertEquals(GameSettings.PLAYER_HP, high.getStats().getHp(),
        "where it stands, but under where it is drawn");

    InteractiveSystem.announce(new SummonCommand(BulletType.DARK_BOLT, "me", 0, seen, 1, 0));
    run(1, player);
    assertEquals(0, InteractiveSystem.getBullets().get(0).getElevation(), "drawn where it is");
    run(80, player);
    assertEquals(GameSettings.PLAYER_HP - GameSettings.SHADOW_MAGE_ATTACK,
        high.getStats().getHp(), "where its body is drawn");
  }

  @Test
  void hammerSplashesEveryoneAroundAndThrowsMobsIntoTheAir() {
    final Zombie ahead = zombieAt(100, 0);
    final Zombie behind = zombieAt(-30, 0);
    final Zombie far = zombieAt(200, 0);
    take("hammer");
    player.attack();
    player.stopAttacking(); // On the ground it smashes as the key is let go of.
    assertEquals(1, InteractiveSystem.getEffects().size());
    run(2, player);
    assertEquals(GameSettings.ZOMBIE_HP - (
        GameSettings.HAMMER_DAMAGE - GameSettings.ZOMBIE_DEFENSE),
        ahead.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP - (
        GameSettings.HAMMER_DAMAGE - GameSettings.ZOMBIE_DEFENSE),
        behind.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, far.getStats().getHp());
    ahead.tick();
    behind.tick();
    assertTrue(ahead.getElevation() > 0);
    assertTrue(ahead.getLocation()[0] > 100);
    assertTrue(behind.getLocation()[0] < -30, "away from the player");
    run(60, player);
    assertTrue(InteractiveSystem.getEffects().isEmpty());
  }

  @Test
  void hammerHitsHarderAndFurtherAroundInTheAir() {
    player.setGround(Ground.FLAT);
    final Zombie far = zombieAt(180, 0);
    final Zombie tooFar = zombieAt(220, 0);
    take("hammer");
    player.jump();
    player.attack();
    assertEquals(288, InteractiveSystem.getEffects().get(0).getTexture().getWidth());
    run(2, player);
    assertEquals(
        GameSettings.ZOMBIE_HP - (GameSettings.HAMMER_JUMP_DAMAGE - GameSettings.ZOMBIE_DEFENSE),
        far.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, tooFar.getStats().getHp());
  }

  @Test
  void hammerUsedInTheAirThrowsItsUserOnceUpOntoGroundFiveLevelsHigher() {
    Ground cliff = (blockX, blockY) -> blockX >= 2 ? 5 : 0;
    player.setGround(cliff);
    player.setLocation(100, 0);
    player.tick();
    player.startMovingRight();
    player.jump();
    run(30, player);
    assertTrue(player.getLocation()[0] < 128, "a jump does not climb five levels");
    assertEquals(0, player.getElevation());

    take("hammer");
    player.jump();
    run(4, player);
    player.attack();
    double highest = 0;
    for (int i = 0; i < 60; i++) {
      if (i == 20) { // Again, still in the air.
        player.stopAttacking();
        player.attack();
      }
      run(1, player);
      highest = Math.max(highest, player.getElevation());
    }
    assertTrue(highest > 5 * Ground.STEP_PX, "over five levels: " + highest);
    assertTrue(highest < 6 * Ground.STEP_PX, "once a jump: " + highest);
    assertTrue(player.getLocation()[0] > 128 + Ground.BLOCK_PX, "well onto the cliff, going on "
        + "in the air: " + player.getLocation()[0]);
    assertEquals(5 * Ground.STEP_PX, player.getElevation());
  }

  @Test
  void anAttackInTheAirDoesNotStopItsAttackerGoingOn() {
    player.setGround(Ground.FLAT);
    player.tick();
    player.startMovingRight();
    player.jump();
    run(2, player);
    final double before = player.getLocation()[0];
    take("hammer"); // A hammer, which strikes in the air.
    player.attack();
    run(4, player);
    assertTrue(player.getStateMachine().isBusy(), "still attacking");
    assertEquals(before + 4 * GameSettings.PLAYER_WALKING_SPEED, player.getLocation()[0], 1e-9);
  }

  @Test
  void staffIsAimedWhileChargedAndFiresOnceLetGoOf() {
    take("staff");
    player.attack();
    player.startMovingForward();
    player.startMovingRight();
    run(GameSettings.STAFF_CHARGE_TICKS - 1, player);
    assertEquals("attackright-staff", player.getStateMachine().getAnimationName());
    run(1, player);
    assertEquals("chargedright-staff", player.getStateMachine().getAnimationName());
    double walked = GameSettings.STAFF_CHARGE_TICKS * GameSettings.PLAYER_WALKING_SPEED
        * GameSettings.STAFF_CHARGE_WALKING_SHARE / Math.sqrt(2);
    assertEquals(walked, player.getLocation()[0], 3, "charging walks at half speed");
    assertEquals(walked, player.getLocation()[1], 3);
    player.setLocation(0, 0);
    assertTrue(InteractiveSystem.getBullets().isEmpty());

    final Zombie inTheWay = zombieAt(200, 200);
    final Zombie elsewhere = zombieAt(300, 0);
    player.stopAttacking();
    player.stopMovingForward();
    player.stopMovingRight();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    run(60, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
    assertEquals(Math.max(0, GameSettings.ZOMBIE_HP - GameSettings.ARCANE_PULSE_DAMAGE),
        inTheWay.getStats().getHp(), "magic, which a zombie does not resist");
    assertEquals(GameSettings.ZOMBIE_HP, elsewhere.getStats().getHp());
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
  void staffLocksOntoTheNearestEnemyAheadAndFiresStraightAtIt() {
    final Zombie behind = zombieAt(-100, 0);
    final Zombie far = zombieAt(450, 0);
    Zombie ahead = zombieAt(300, 120);
    take("staff");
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
    assertEquals(Math.max(0, GameSettings.ZOMBIE_HP - GameSettings.ARCANE_PULSE_DAMAGE),
        ahead.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, behind.getStats().getHp());
    assertEquals(GameSettings.ZOMBIE_HP, far.getStats().getHp());
  }

  @Test
  void rangedWeaponLocksOntoFlyingEnemyBeforeNearerOneOnTheGround() {
    final Zombie near = zombieAt(150, 0);
    Bat bat = new Bat("bat", new TextureFactory());
    bat.setLocation(400, 0);
    bat.setGround(Ground.FLAT);
    run(2, bat);
    for (String weapon : new String[] {"staff", "spear"}) {
      take(weapon);
      player.attack();
      assertSame(bat, player.getStateMachine().getTarget(), weapon);
      player.transformItem();
      player.stopAttacking();
      run(1, player);
    }
    assertEquals(GameSettings.ZOMBIE_HP, near.getStats().getHp());
  }

  @Test
  void meleeWeaponIsNeverUsedInHammersBounceButRangedOneIs() {
    bounceOffHammer();
    take("sword");
    player.attack();
    assertEquals("hammer", player.getStateMachine().getAnimationName().replaceAll(".*-", ""),
        "the sword cuts nothing short");
    player.stopAttacking();
    take("staff");
    player.attack();
    assertNotNull(player.getStateMachine().getAim(), "the staff is charged at once");
  }

  @Test
  void spearStuckInTheGroundLooksPlantedThereAndGlows() {
    take("spear");
    player.attack();
    run(GameSettings.SPEAR_CHARGE_TICKS + 1, player);
    player.stopAttacking();
    run(2, player);
    Bullet spear = InteractiveSystem.getBullets().get(0);
    Texture flying = spear.getTexture();
    run(40, player);
    Texture stuck = spear.getTexture();
    assertArrayEquals(spear.getLocation(), spear.getLastLocation(), 1e-9,
        "it leaves no more laser once stuck");
    assertNotSame(flying, stuck);
    assertEquals(GameSettings.SPEAR_STUCK_SIZE, stuck.getWidth());
    java.awt.image.BufferedImage first = stuck.getImage();
    run(10, player);
    assertNotSame(first, stuck.getImage(), "it pulses");
  }

  @Test
  void staffLocksOntoPlayersTooWhileTheyLive() {
    final Zombie zombie = zombieAt(300, 0);
    Player other = friendAt("other", 200, 0);
    take("staff");
    player.attack();
    assertSame(other, player.getStateMachine().getTarget());
    other.getStats().setHp(0);
    run(1, player);
    assertSame(zombie, player.getStateMachine().getTarget());
  }

  @Test
  void staffsBulletHomesInOnWhomItWasLockedOnto() {
    Player runner = friendAt("runner", 400, 0);
    final Player inTheWay = friendAt("in the way", 250, 300);
    fireStaffRight();
    runner.startMovingForward();
    run(80, player, runner);
    assertEquals(GameSettings.PLAYER_HP - 7, runner.getStats().getHp(), "it follows them");
    assertEquals(GameSettings.PLAYER_HP, inTheWay.getStats().getHp());

    runner.stopMovingForward();
    runner.setLocation(400, 0);
    fireStaffRight();
    inTheWay.setLocation(200, 0);
    run(80, player, inTheWay);
    assertEquals(GameSettings.PLAYER_HP - 7, inTheWay.getStats().getHp(),
        "it hits whoever is there");
  }

  @Test
  void staffsBulletTouchesOnlyWhatItsRoundPictureDoes() {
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
  void staffTurnsItsUserToAnEnemyElsewhereButNotOutOfRange() {
    final Zombie above = zombieAt(20, GameSettings.STAFF_LOCK_RANGE + 5);
    take("staff");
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
  void theMovementKeysWithShiftHeldChooseAmongEnemiesWhileStaffIsCharged() {
    final Zombie right = zombieAt(200, 0);
    final Zombie further = zombieAt(300, 50);
    final Zombie up = zombieAt(0, 300);
    take("staff");
    player.attack();
    player.startRunning();
    run(3, player);
    assertSame(right, player.getStateMachine().getTarget());
    assertSame(further, targetAfter(player::startMovingForward, player::stopMovingForward));
    assertSame(up, targetAfter(player::startMovingForward, player::stopMovingForward));
    assertEquals("attackup-staff", player.getStateMachine().getAnimationName());
    assertSame(up, targetAfter(player::startMovingLeft, player::stopMovingLeft), "nobody there");
    assertSame(right, targetAfter(player::startMovingRight, player::stopMovingRight));
    assertSame(further, targetAfter(player::startMovingRight, player::stopMovingRight));
    assertSame(further, targetAfter(player::startMovingRight, player::stopMovingRight),
        "no enemy to the right of the current target");
    assertSame(right, targetAfter(player::startMovingLeft, player::stopMovingLeft));
    assertEquals(0, player.getLocation()[0], "standing all along");
    assertEquals(0, player.getLocation()[1]);

    player.stopRunning();
    assertSame(right, targetAfter(player::startMovingForward, player::stopMovingForward),
        "without shift, the keys walk");
    assertTrue(player.getLocation()[1] > 0);
  }

  @Test
  void staffStaysAimedAtItsEnemyWhileItsUserWalksAnyWay() {
    final Zombie right = zombieAt(300, 0);
    zombieAt(0, 400);
    take("staff");
    player.attack();
    assertSame(right, player.getStateMachine().getTarget());
    assertSame(right, targetAfter(player::startMovingForward, player::stopMovingForward));
    assertEquals("attackright-staff", player.getStateMachine().getAnimationName(), "facing it");
    assertTrue(player.getLocation()[1] > 0, "walked up");
    assertSame(right, targetAfter(player::startMovingLeft, player::stopMovingLeft));
  }

  @Test
  void whoeverWalksOnAfterChargingFacesTheirWay() {
    zombieAt(-200, 0);
    take("staff");
    player.startMovingRight();
    player.attack();
    run(3, player);
    assertEquals("attackleft-staff", player.getStateMachine().getAnimationName());
    player.stopAttacking();
    run(1, player);
    assertEquals("moveright", player.getStateMachine().getAnimationName());
  }

  private void fireStaffRight() {
    take("staff");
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
  void staffsBulletExplodesOnTheFirstItTouches() {
    // Players, who stand still and have the hp to survive it.
    final Player touched = friendAt("touched", 300, 0);
    final Player near = friendAt("near", 300, 120);
    final Player behind = friendAt("behind", 500, -150);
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
  void staffsBulletThatTouchesNobodyVanishesAtTheEndOfItsRange() {
    fireStaffRight();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    int flight = (int) (GameSettings.ARCANE_PULSE_RANGE / GameSettings.ARCANE_PULSE_SPEED);
    run(flight - 5, player);
    assertEquals(1, InteractiveSystem.getBullets().size(), "still on its way");
    run(10, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
    assertTrue(InteractiveSystem.getEffects().isEmpty());
  }

  @Test
  void weaponTakenOutOfHandWhileChargingKeepsItsCharge() {
    take("staff");
    player.attack();
    int half = GameSettings.STAFF_CHARGE_TICKS / 2;
    run(half, player);
    take("sword"); // Mid-charge.
    player.stopAttacking();
    assertFalse(player.getStateMachine().isCharged());
    run(30, player);
    take("staff");
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS - half - 1, player);
    assertFalse(player.getStateMachine().isCharged(), "not before its time");
    run(1, player);
    assertTrue(player.getStateMachine().isCharged(), "went on from where it was");

    take("sword"); // Charged.
    player.stopAttacking();
    take("staff");
    player.attack();
    run(1, player);
    assertTrue(player.getStateMachine().isCharged(), "ready again at once");
    player.stopAttacking();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size(), "and fires");
  }

  /** Charges the staff, keeps the charge in it, and lets go of the keys. */
  private void keepCharge() {
    take("staff");
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS, player);
    player.transformItem();
    player.stopAttacking();
    run(2, player);
  }

  @Test
  void chargedStaffExplodesOnTheNearestAheadWithinItsReach() {
    keepCharge();
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "kept, not fired");
    Player target = friendAt("target", 130, 0);
    Player near = friendAt("near", 130, 120);
    player.attack();
    assertEquals("attackright-chargedstaff", player.getStateMachine().getAnimationName());
    run(60, player, target, near);
    int burst = 2 * GameSettings.ARCANE_PULSE_DAMAGE;
    assertEquals(GameSettings.PLAYER_HP - burst, target.getStats().getHp(), "twice the bullet's");
    assertEquals(GameSettings.PLAYER_HP - burst, near.getStats().getHp());
    assertEquals(360, target.getLocation()[0], 1, "away from the attacker");
  }

  @Test
  void keptChargeIsLetGoWithTheSameKeySoTheStaffChargesAnew() {
    keepCharge();
    player.transformItem();
    player.attack();
    assertNotNull(player.getStateMachine().getAim(), "charging, not striking");
    assertEquals("attackright-staff", player.getStateMachine().getAnimationName());
  }

  @Test
  void moonlightSwordLetGoOfEarlySlashesEveryoneInItsFanFurtherThanSwordWithMagicThenCoolsDown() {
    final Zombie zombie = zombieAt(GameSettings.SWORD_RANGE + 40, 0);
    final Zombie nearer = zombieAt(80, 40);
    take("moonlightsword");
    assertEquals("moonlightsword", player.getHeldItem().getName());
    player.attack();
    assertNotNull(player.getStateMachine().getAim(), "every press charges it");
    run(5, player);
    assertEquals("attackright-moonlightsword", player.getStateMachine().getAnimationName());
    player.stopAttacking();
    assertEquals("attackright-moonlightswordslash", player.getStateMachine().getAnimationName());
    run(2, player, zombie, nearer);
    for (Zombie hit : List.of(zombie, nearer)) {
      assertEquals(Math.max(0, GameSettings.ZOMBIE_HP - GameSettings.MOONLIGHT_SWORD_DAMAGE),
          hit.getStats().getHp(), "everyone in the fan");
    }
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "no wave before it is charged");

    run(30, player);
    player.attack();
    assertNull(player.getStateMachine().getAim(), "still cooling down");
    run(GameSettings.MOONLIGHT_SWORD_ATTACK_INTERVAL, player);
    player.stopAttacking();
    player.attack();
    assertNotNull(player.getStateMachine().getAim());
  }

  @Test
  void chargedMoonlightSwordsWaveFliesThroughEveryoneStunningThemAndThrowingThemBack() {
    final Player near = friendAt("near", 400, 0);
    final Player far = friendAt("far", 600, 0);
    final Player aside = friendAt("aside", 500, GameSettings.SWORD_WAVE_WIDTH / 2.0 - 30);
    final Player beyond = friendAt("beyond", 500, GameSettings.SWORD_WAVE_WIDTH / 2.0 + 80);
    take("moonlightsword");
    player.attack();
    run(GameSettings.MOONLIGHT_SWORD_CHARGE_TICKS + 1, player);
    player.stopAttacking();
    run(2, player, near, far, aside, beyond);
    assertEquals(1, InteractiveSystem.getBullets().size(), "the wave");
    run(60, player, near, far, aside, beyond);
    assertEquals(GameSettings.PLAYER_HP, beyond.getStats().getHp(), "beyond its width");
    for (Player hit : List.of(near, far, aside)) {
      assertEquals(GameSettings.PLAYER_HP - GameSettings.SWORD_WAVE_DAMAGE, hit.getStats().getHp(),
          hit.getId() + " hit once, by magic");
      assertTrue(hit.getStateMachine().isStunned());
    }
    assertTrue(far.getLocation()[0] > 600 + GameSettings.SWORD_WAVE_KNOCKBACK / 2, "thrown back");
  }

  @Test
  void thrownSpearFliesThroughEveryoneSettingThemOnFireAndSticksTwelveBlocksAway() {
    final Player near = friendAt("near", 300, 0);
    final Player far = friendAt("far", 500, 0);
    take("spear");
    Item spear = player.getHeldItem();
    assertEquals("spear", spear.getName());
    player.attack();
    assertNotNull(player.getStateMachine().getAim());
    player.stopAttacking();
    run(2, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "let go of too early, it is not thrown");

    player.attack();
    run(3 * GameSettings.SPEAR_CHARGE_TICKS, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "never thrown while the key is held");
    player.stopAttacking();
    run(2, player);
    assertEquals(1, InteractiveSystem.getBullets().size());
    assertNotSame(spear.getTexture(near), spear.getTexture(player), "out of hand");
    for (int i = 0; i < 70; i++) {
      run(1, player, near, far);
    }
    for (Player hit : List.of(near, far)) {
      assertTrue(hit.getStats().getHp()
          <= GameSettings.PLAYER_HP - (GameSettings.SPEAR_DAMAGE - GameSettings.PLAYER_DEFENSE),
          hit.getId() + " " + hit.getStats().getHp());
      assertTrue(hit.getStateMachine().getStatuses().stream()
          .anyMatch(status -> status instanceof game.interactor.gamemodel.entitystates.BurnState),
          hit.getId() + " on fire");
    }
    assertEquals(1, InteractiveSystem.getBullets().size(), "stuck in the ground");
    double stuckAt = InteractiveSystem.getBullets().get(0).getLocation()[0];
    assertEquals(GameSettings.SPEAR_RANGE, stuckAt, GameSettings.SPEAR_SPEED + 1);
    run(30, player);
    assertEquals(stuckAt, InteractiveSystem.getBullets().get(0).getLocation()[0], 1e-9);
  }

  @Test
  void spearIsCalledBackThroughWhoeverIsInTheWayAndThrownAgainWhileLater() {
    take("spear");
    final Item spear = player.getHeldItem();
    player.attack();
    run(GameSettings.SPEAR_CHARGE_TICKS + 1, player);
    player.stopAttacking();
    run(60, player);
    final Player between = friendAt("between", GameSettings.SPEAR_RANGE / 2.0, 0);

    player.attack(); // Calls it back.
    assertNull(player.getStateMachine().getAim(), "not aiming");
    player.stopAttacking();
    for (int i = 0; i < 120 && !InteractiveSystem.getBullets().isEmpty(); i++) {
      run(1, player, between);
    }
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "back in hand");
    assertEquals(GameSettings.PLAYER_HP
        - (GameSettings.RETURNING_SPEAR_DAMAGE - GameSettings.PLAYER_DEFENSE),
        between.getStats().getHp(), "hit on the way, not set on fire");
    run(2, player);
    assertSame(spear.getTexture(between), spear.getTexture(player));

    player.attack();
    assertNull(player.getStateMachine().getAim(), "cooling down");
    player.stopAttacking();
    run(GameSettings.SPEAR_ATTACK_INTERVAL, player);
    player.attack();
    assertNotNull(player.getStateMachine().getAim());
  }

  @Test
  void spearAimedInTheAirHoldsItsUserThereUntilThrownOrPutAway() {
    bounceOffHammer();
    take("spear");
    player.attack();
    double height = player.getElevation();
    assertTrue(height > 0);
    player.startMovingRight();
    run(20, player);
    assertTrue(player.getStateMachine().isHovering());
    assertEquals(height, player.getElevation(), 1e-9, "hangs there");
    assertEquals(0, player.getLocation()[0], 1e-9, "unable to walk");
    player.transformItem();
    assertNull(player.getStateMachine().getAim(), "put away");
    run(120, player);
    assertEquals(0, player.getElevation(), 1e-9, "down again");
  }

  @Test
  void everyRangedWeaponChargedInHammersBounceHoldsItsUserThere() {
    for (String weapon : new String[] {"staff", "spear"}) {
      startWithTheStartingItems();
      bounceOffHammer();
      take(weapon);
      player.attack();
      double height = player.getElevation();
      run(20, player);
      assertTrue(player.getStateMachine().isHovering(), player.getHeldItem().getName());
      assertEquals(height, player.getElevation(), 1e-9);
      assertTrue(player.getStateMachine().getStatusTicksLeft(StatusType.INVINCIBLE) > 0,
          "invincible while they charge up there, golden light and all");
      assertTrue(player.isInvincible());
      player.transformItem(); // Puts the charge away.
      player.stopAttacking();
      run(GameSettings.HOVER_INVINCIBLE_TICKS, player);
      assertFalse(player.isInvincible(), "until the charge is over");
    }
  }

  @Test
  void inTheAirOnlyChargedAttackOrHammerStrikes() {
    player.setGround(Ground.FLAT);
    for (String weapon : new String[] {"sword", "spear", "staff"}) {
      take(weapon);
      player.jump();
      run(4, player);
      player.attack();
      run(1, player);
      assertFalse(player.getStateMachine().isBusy(), weapon + " does nothing up there");
      assertNull(player.getStateMachine().getAim(), weapon + " is not charged in a jump");
      player.stopAttacking();
      run(60, player);
    }
    take("hammer");
    player.jump();
    run(4, player);
    player.attack();
    assertTrue(player.getStateMachine().isBusy(), "a hammer smashes down");
  }

  @Test
  void thrownUpByHammerItsUserCannotSmashAgainButChargesAtOnce() {
    player.setGround(Ground.FLAT);
    take("hammer");
    player.jump();
    run(4, player);
    player.attack();
    player.stopAttacking();
    run(1, player);
    assertTrue(player.isBouncing());
    assertTrue(player.getStateMachine().isBusy(), "still smashing");

    take("spear");
    player.attack();
    assertNotNull(player.getStateMachine().getAim(), "the spear is aimed at once");
    assertTrue(player.getStateMachine().isHovering());
    player.transformItem();
    player.stopAttacking();

    take("hammer");
    run(30, player);
    assertTrue(player.isBouncing(), "still in the air");
    player.attack();
    assertFalse(player.getStateMachine().isBusy(), "no second smash before landing");
    player.stopAttacking();
    run(120, player);
    player.jump();
    run(4, player);
    player.attack();
    assertTrue(player.getStateMachine().isBusy(), "smashes again on the next jump");
  }

  @Test
  void chargedMoonlightSwordGlowsOnAfterItsFlashUntilLetGoOf() {
    take("moonlightsword");
    player.attack();
    run(GameSettings.MOONLIGHT_SWORD_CHARGE_TICKS - 1, player);
    assertEquals("attackright-moonlightsword", player.getStateMachine().getAnimationName());
    run(2, player);
    assertEquals("chargedright-moonlightsword", player.getStateMachine().getAnimationName());
    run(20, player);
    assertEquals("glowingright-moonlightsword", player.getStateMachine().getAnimationName());
    player.stopAttacking();
    assertEquals("attackright-moonlightswordslash", player.getStateMachine().getAnimationName());

    run(GameSettings.MOONLIGHT_SWORD_ATTACK_INTERVAL, player);
    take("staff");
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS + 30, player);
    assertEquals("attackright-staff", player.getStateMachine().getAnimationName(),
        "a staff, which has no glow, shows charging it again");
  }

  @Test
  void moonlightSwordFloatsTwiceAsBigAsInTheHotbar() {
    take("moonlightsword");
    Item moonlightSword = player.getHeldItem();
    assertEquals(GameSettings.ITEM_SIZE, moonlightSword.getTexture(player).getWidth());
    assertEquals(2 * GameSettings.ITEM_SIZE, moonlightSword.getFloatingTexture(player).getWidth());
    take("sword");
    assertSame(player.getHeldItem().getTexture(player),
        player.getHeldItem().getFloatingTexture(player), "a sword floats as it is");
  }

  @Test
  void moonlightSwordIsTooHeavyToChargeOrSwingInTheAir() {
    player.setGround(Ground.FLAT);
    take("moonlightsword");
    player.jump();
    run(4, player);
    player.attack();
    assertNull(player.getStateMachine().getAim(), "not charged up there");
    player.stopAttacking();
    run(60, player);

    player.attack();
    run(GameSettings.MOONLIGHT_SWORD_CHARGE_TICKS + 1, player);
    assertTrue(player.getStateMachine().isCharged());
    player.jump();
    run(4, player);
    player.stopAttacking();
    run(2, player);
    assertFalse(player.getStateMachine().isBusy(), "no slash in the air");
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "nor a wave");
    run(60, player);
    player.attack();
    assertNotNull(player.getStateMachine().getAim(), "not cooling down: it never slashed");
  }

  @Test
  void moonlightSwordsWaveStrikesDownEnemyBulletsAndFadesFifteenBlocksAway() {
    final Zombie shooter = zombieAt(2000, 0);
    take("moonlightsword");
    player.attack();
    run(GameSettings.MOONLIGHT_SWORD_CHARGE_TICKS + 1, player);
    InteractiveSystem.announce(new SummonCommand(BulletType.DARK_BOLT, shooter.getId(),
        600, player.getBox().getCenterY() + 100, -1, 0));
    player.stopAttacking();
    run(2, player);
    assertEquals(2, InteractiveSystem.getBullets().size());
    run(40, player);
    assertEquals(1, InteractiveSystem.getBullets().size(), "the bolt is struck down");
    assertEquals(BulletType.SWORD_WAVE, InteractiveSystem.getBullets().get(0).getType());
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    run((int) (GameSettings.SWORD_WAVE_RANGE / GameSettings.SWORD_WAVE_SPEED), player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "gone, fifteen blocks away");
  }

  /** Fires a dark bolt flying left from a place, and returns it once it is out. */
  private Bullet boltAt(Zombie shooter, double x, double y) {
    List<Bullet> before = InteractiveSystem.getBullets();
    InteractiveSystem.announce(
        new SummonCommand(BulletType.DARK_BOLT, shooter.getId(), x, y, -1, 0));
    run(2, player); // Told with the next tick, and summoned on the one after.
    return InteractiveSystem.getBullets().stream()
        .filter(bullet -> bullet.getType() == BulletType.DARK_BOLT && !before.contains(bullet))
        .findFirst().orElseThrow();
  }

  @Test
  void spearStrikesDownEnemyBulletsOnItsWayThereAndBack() {
    final Zombie shooter = zombieAt(3000, 0);
    final double line = player.getSeenBox().getCenterY();
    take("spear");
    player.attack();
    run(GameSettings.SPEAR_CHARGE_TICKS + 1, player);
    Bullet onTheWay = boltAt(shooter, 400, line + 10);
    final Bullet aside = boltAt(shooter, 400, line + 200);
    player.stopAttacking();
    run(10, player);
    assertTrue(onTheWay.isOver(), "struck down as the spear flew through it");
    assertFalse(aside.isOver(), "well off its way");
    run(30, player); // Stuck in the ground, and its thrower ready again.

    final Bullet onTheWayBack = boltAt(shooter, 300, line - 10);
    player.attack();
    player.stopAttacking();
    run(10, player);
    assertTrue(onTheWayBack.isOver(), "struck down as the spear came back through it");
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
  }

  @Test
  void spearFliesSeenOnlyByItsLaserAndIsCaughtWithBurst() {
    take("spear");
    player.attack();
    run(GameSettings.SPEAR_CHARGE_TICKS + 1, player);
    player.stopAttacking();
    int effects = InteractiveSystem.getEffects().size();
    run(2, player);
    assertFalse(InteractiveSystem.getBullets().get(0).isSeen(), "a laser in flight");
    assertTrue(InteractiveSystem.getEffects().size() > effects, "its laser");
    run(30, player);
    assertTrue(InteractiveSystem.getBullets().get(0).isSeen(), "the spear, stuck");

    player.attack();
    player.stopAttacking();
    boolean caught = false;
    for (int i = 0; i < 60 && !caught; i++) {
      run(1, player);
      caught = InteractiveSystem.getBullets().isEmpty();
    }
    assertTrue(caught, "back within "
        + GameSettings.SPEAR_RANGE / GameSettings.RETURNING_SPEAR_SPEED + " ticks or so");
    assertTrue(InteractiveSystem.getEffects().stream()
        .anyMatch(effect -> effect.getTexture().getWidth() == GameSettings.SPEAR_CATCH_SIZE),
        "a burst of sparks in the hand");
  }

  @Test
  void chargedStaffKeepsItsChargeUntilItHits() {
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
  void onlyStaffHeldChargedKeepsItsCharge() {
    final Player friend = friendAt("friend", 900, 0);
    take("staff");
    final Item staff = player.getHeldItem();
    player.transformItem();
    player.attack();
    player.transformItem(); // Not charged yet.
    assertNotNull(player.getStateMachine().getAim(), "still charging");
    assertSame(staff.getTexture(friend), staff.getTexture(player));
    player.stopAttacking();

    keepCharge();
    assertNotSame(staff.getTexture(friend), staff.getTexture(player), "only its user's");
    player.transformItem();
    assertSame(staff.getTexture(friend), staff.getTexture(player), "let go of with the same key");
  }

  @Test
  void chargedStaffHasItsAnimationsEveryWay() {
    for (String way : List.of("up", "down", "left", "right")) {
      assertEquals(15, new TextureFactory()
          .loadTexture("textures/player/default/attack" + way + "-chargedstaff", 1, 1)
          .getDurationTicks());
    }
  }

  @Test
  void staffLetGoOfTooEarlyDoesNotFire() {
    take("staff");
    player.attack();
    run(GameSettings.STAFF_CHARGE_TICKS - 1, player);
    player.stopAttacking();
    assertFalse(player.getStateMachine().isBusy());
    run(2, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
  }

  @Test
  void choosingAnotherItemCancelsTheCharge() {
    take("staff");
    player.attack();
    take("sword");
    assertNull(player.getStateMachine().getAim());
    player.stopAttacking();
    run(2, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty());
  }

  @Test
  void potionIsDrunkStraightFromItsSlotOncePerPressLeavingTheWeaponInHand() {
    take("staff");
    player.getStats().setHp(5);
    for (int i = 0; i < 20; i++) {
      player.useSlot(POTION_SLOT); // Pressed again while drinking, it does nothing.
      run(1, player);
    }
    assertEquals(13, player.getStats().getHp());
    assertEquals(GameSettings.STARTING_POTIONS - 1,
        player.getInventory().getStack(POTION_SLOT).count());
    assertEquals("staff", player.getHeldItem().getName(), "still in hand");
    run(60, player);
    player.useSlot(POTION_SLOT);
    assertEquals(GameSettings.STARTING_POTIONS - 2,
        player.getInventory().getStack(POTION_SLOT).count());
    player.useSlot(7);
    assertEquals("staff", player.getHeldItem().getName(), "an empty slot does nothing");
  }

  /** Shoots an electro arrow from a zombie away to the right, straight at the player. */
  private Zombie shootElectroArrowAtPlayer() {
    Zombie shooter = zombieAt(600, 0);
    InteractiveSystem.announce(new SummonCommand(BulletType.ELECTRO_ARROW, shooter.getId(),
        200, player.getSeenBox().getCenterY(), -1, 0));
    return shooter;
  }

  @Test
  void electroArrowSticksInThoseWithoutAShieldUp() {
    shootElectroArrowAtPlayer();
    run(10, player);
    assertEquals(1, InteractiveSystem.getBullets().size(), "stuck in them");
    assertTrue(player.getStats().getHp() < GameSettings.PLAYER_HP);
  }

  @Test
  void electroArrowBlockedByAShieldIsGoneWithoutBursting() {
    player.raiseShield();
    run(GameSettings.PARRY_TICKS + 1, player); // Blocking, no longer parrying.
    assertFalse(player.isParrying());
    shootElectroArrowAtPlayer();
    run(10, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "gone, not stuck");
    int blocked = player.getStats().getHp();
    assertTrue(blocked < GameSettings.PLAYER_HP, "the shield takes only some of it");
    run(GameSettings.ELECTRO_ARROW_FUSE_TICKS + 10, player);
    assertEquals(blocked, player.getStats().getHp(), "no blast follows");
    assertEquals(0, player.getStateMachine().getStatusTicksLeft(StatusType.SHOCK), "or shock");
  }

  @Test
  void electroArrowParriedIsGoneAndItsShooterStunned() {
    player.raiseShield();
    Zombie shooter = shootElectroArrowAtPlayer();
    run(6, player);
    assertTrue(InteractiveSystem.getBullets().isEmpty(), "gone, not stuck");
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    run(2, player);
    assertFalse(shooter.getStateMachine().canAct(), "the shooter is stunned");
  }

  @Test
  void anotherComputersPlayerHoldsTheirShieldUpWhileSeenToHoldIt() {
    Player other = new Player("other", new TextureFactory());
    other.loadTexture();
    other.follow(100, 0);
    other.show("shieldleft");
    assertTrue(other.isShieldRaised());
    other.show("moveleft");
    assertFalse(other.isShieldRaised());
  }

  @Test
  void newlyRaisedShieldStunsTheAttackerAndThenNothingHurtsForMoment() {
    Zombie one = zombieAt(400, 0);
    final Zombie other = zombieAt(400, 100);
    player.raiseShield();
    hitPlayer(one.getId(), 3);
    assertFalse(player.isParrying(), "a parry ends as soon as it succeeds");
    hitPlayer(other.getId(), 3);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    run(2, player);
    assertTrue(other.getStateMachine().canAct(), "only the parried attacker is stunned");
    assertFalse(one.getStateMachine().canAct());
    double[] before = one.getLocation().clone();
    run(GameSettings.PARRY_STUN_TICKS / 2, one);
    assertEquals(before[0], one.getLocation()[0], "stunned");
    run(GameSettings.PARRY_STUN_TICKS, one);
    assertTrue(one.getStateMachine().canAct());
    assertTrue(one.getLocation()[0] < before[0], "walking again");
  }

  @Test
  void parryMakesThePlayerInvincibleAndPureWhileTheShieldStaysUpOnlyBlocking() {
    Zombie zombie = zombieAt(400, 0);
    player.addStatus(StatusType.DRAIN.create(GameSettings.DARK_BOLT_STATUS_TICKS));
    player.raiseShield();
    hitPlayer(zombie.getId(), 3);
    assertTrue(player.isInvincible());
    assertTrue(player.getStateMachine().getStatuses().stream()
        .noneMatch(StatusState::isHarmful), "purified");
    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    assertTrue(player.getStateMachine().getStatuses().stream()
        .noneMatch(StatusState::isHarmful), "and kept pure");
    assertFalse(player.isParrying());
    assertTrue(player.isShieldRaised(), "the shield stays up");
    assertTrue(player.isBlocking());
    player.lowerShield();
    player.raiseShield();
    assertFalse(player.isShieldRaised(), "lowered, it rests first");
    assertFalse(player.isParrying());

    run(GameSettings.PARRY_REWARD_TICKS + 1, player);
    assertFalse(player.isInvincible());
    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    assertTrue(player.getStateMachine().getStatuses().stream()
        .anyMatch(StatusState::isHarmful), "pure no longer");
  }

  @Test
  void aShieldParriesOnlyAsItIsRaisedHoweverLongItIsHeldOrWhereverTheyTurn() {
    player.setGround(Ground.FLAT);
    player.raiseShield();
    hitPlayer("someone", 3);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp(), "parried");
    for (int tick = 0; tick < GameSettings.SHIELD_TICKS - 5; tick++) {
      player.raiseShield(); // The key held down repeats.
      if (tick % 20 == 0) {
        player.startMovingLeft();
      } else if (tick % 20 == 10) {
        player.stopMovingLeft();
        player.startMovingRight();
      }
      assertFalse(player.isParrying(), "no new parry at tick " + tick);
      run(1, player);
      assertTrue(player.getStateMachine().isPosing("shield"),
          "held still, never flashing again, at tick " + tick);
    }
    assertTrue(player.isShieldRaised());
    run(GameSettings.PARRY_REWARD_TICKS, player);
    hitPlayer("someone", 10);
    assertTrue(player.getStats().getHp() < GameSettings.PLAYER_HP, "only blocked");
  }

  @Test
  void shieldCanBeHeldUpToThreeSecondsAndIsLoweredTheMomentItIsLetGoOf() {
    assertEquals(3 * GameSettings.FPS, GameSettings.SHIELD_TICKS);
    player.raiseShield();
    run(30, player);
    assertEquals(1 - 30.0 / GameSettings.SHIELD_TICKS, player.getShieldTimeLeft(), 1e-9);
    player.lowerShield();
    assertFalse(player.isShieldRaised(), "at once");
    assertEquals(0, player.getShieldTimeLeft());
    assertEquals(1, player.getShieldCooldownLeft(), 1e-9);
    run(GameSettings.SHIELD_COOLDOWN / 2, player);
    assertEquals(0.5, player.getShieldCooldownLeft(), 1e-9);
    run(GameSettings.SHIELD_COOLDOWN / 2, player);
    assertEquals(0, player.getShieldCooldownLeft());

    player.raiseShield();
    assertTrue(player.getStateMachine().isPosing("parry"), "flashing as it is raised");
    run(GameSettings.PARRY_TICKS + 1, player);
    assertTrue(player.getStateMachine().isPosing("shield"), "then held still");
    run(GameSettings.SHIELD_TICKS - GameSettings.PARRY_TICKS - 2, player);
    assertTrue(player.isShieldRaised(), "held three seconds");
    run(2, player);
    assertFalse(player.isShieldRaised(), "and no longer");
  }

  @Test
  void aRaisedShieldAddsDefenseAndMagicResistOnlyWhileItIsUp() {
    assertEquals(GameSettings.PLAYER_DEFENSE, player.getDefense());
    assertEquals(GameSettings.PLAYER_MAGIC_RESIST, player.getMagicResist());
    player.raiseShield();
    run(GameSettings.PARRY_TICKS + 1, player);
    assertEquals(GameSettings.PLAYER_DEFENSE + GameSettings.SHIELD_DEFENSE_BONUS,
        player.getDefense());
    assertEquals(GameSettings.PLAYER_MAGIC_RESIST + GameSettings.SHIELD_MAGIC_RESIST_BONUS,
        player.getMagicResist());

    hitPlayer("someone", 10);
    int physical = 10 - GameSettings.PLAYER_DEFENSE - GameSettings.SHIELD_DEFENSE_BONUS;
    assertEquals(GameSettings.PLAYER_HP - physical, player.getStats().getHp(), "10 - (1 + 5)");
    InteractiveSystem.execute(List.of(
        new HitCommand("me", "someone", 10, 0, 0, false).as(DamageType.MAGIC)));
    int magic = 10 * (100 - GameSettings.PLAYER_MAGIC_RESIST
        - GameSettings.SHIELD_MAGIC_RESIST_BONUS) / 100;
    assertEquals(GameSettings.PLAYER_HP - physical - magic, player.getStats().getHp(),
        "40% of the magic off");
    hitPlayer("someone", 2);
    assertEquals(GameSettings.PLAYER_HP - physical - magic - 1, player.getStats().getHp(),
        "still at least 1");

    player.lowerShield();
    assertEquals(GameSettings.PLAYER_DEFENSE, player.getDefense(), "gone with the shield");
    assertEquals(GameSettings.PLAYER_MAGIC_RESIST, player.getMagicResist());
  }

  @Test
  void behindTheShieldThePlayerWalksAtHalfSpeedCannotRunAndItGetsTooHeavy() {
    player.setGround(Ground.FLAT);
    player.raiseShield();
    player.startMovingRight();
    run(GameSettings.PARRY_TICKS + 1, player);
    assertEquals("shieldright", player.getStateMachine().getAnimationName());
    assertFalse(player.getStateMachine().isRunning(), "no running behind a shield");
    double from = player.getLocation()[0];
    run(10, player);
    double shielded = player.getLocation()[0] - from;
    assertTrue(shielded > 0, "walking on behind it");

    run(GameSettings.SHIELD_TICKS, player);
    assertFalse(player.isShieldRaised(), "too heavy");
    from = player.getLocation()[0];
    run(10, player);
    assertEquals(shielded * 2, player.getLocation()[0] - from, 1e-6, "at half the speed");

    player.raiseShield(); // Still the same press.
    assertEquals("moveright", player.getStateMachine().getAnimationName());
    player.lowerShield();
    player.raiseShield();
    assertEquals("moveright", player.getStateMachine().getAnimationName(), "too soon");
    player.lowerShield();
    run(GameSettings.SHIELD_COOLDOWN, player);
    player.raiseShield();
    assertEquals("parryright", player.getStateMachine().getAnimationName());
  }

  @Test
  void shieldCanBeRaisedInTheMiddleOfAnAttackOrOfCharging() {
    player.attack();
    run(2, player);
    assertTrue(player.getStateMachine().isBusy());
    player.raiseShield();
    assertTrue(player.isParrying());
    assertEquals("parryright", player.getStateMachine().getAnimationName());
    player.lowerShield();
    player.stopAttacking();

    run(GameSettings.SHIELD_COOLDOWN + 1, player);
    take("staff");
    player.attack();
    run(2, player);
    player.raiseShield();
    assertTrue(player.isParrying());
    assertNull(player.getStateMachine().getAim(), "no longer charging");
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
  void holdingTheAttackKeyThePlayerParriesTheMomentTheShieldKeyIsPressed() {
    player.attack();
    player.attack(); // Held down: the key repeats.
    assertEquals("attackright-sword", player.getStateMachine().getAnimationName());
    player.raiseShield();
    assertTrue(player.isParrying(), "at once, in the middle of the attack");
    player.attack();
    player.attack(); // Still held down: it does not lower the shield.
    assertTrue(player.isParrying());
    assertEquals("parryright", player.getStateMachine().getAnimationName());
  }

  @Test
  void stunnedPlayerCanDoNothing() {
    player.getStats().setHp(5);
    player.addStatus(StatusType.STUN.create(GameSettings.PARRY_STUN_TICKS));
    player.useSlot(POTION_SLOT);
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
  void defenseTakesHpOffPhysicalHitsAndMagicResistanceShareOfMagicOnes() {
    assertEquals(9, DamageType.PHYSICAL.against(19, 10, 20));
    assertEquals(1, DamageType.PHYSICAL.against(5, 10, 20), "at least one");
    assertEquals(0, DamageType.PHYSICAL.against(0, 10, 20), "unless it does no harm");
    assertEquals(15, DamageType.MAGIC.against(19, 10, 20), "15.2, rounded down");
    assertEquals(0, DamageType.MAGIC.against(1, 10, 20));

    hitPlayer("someone", 10);
    assertEquals(GameSettings.PLAYER_HP - (10 - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp());
    player.getStats().setHp(GameSettings.PLAYER_HP);
    InteractiveSystem.execute(List.of(
        new HitCommand("me", "someone", 10, 0, 0, false).as(DamageType.MAGIC)));
    assertEquals(GameSettings.PLAYER_HP - 10 * (100 - GameSettings.PLAYER_MAGIC_RESIST) / 100,
        player.getStats().getHp());
  }

  @Test
  void commandsReadBackAndNameThePlayerAsTheServerDoes() {
    for (SystemCommand command : List.of(
        new HitCommand("me", "zombie-1", 4, -72.0, 0.5, true),
        new HitCommand("me", "zombie-1", 4, -72.0, 0.5, true).as(DamageType.MAGIC),
        new HitCommand("me", "m", 4, 0, 0, false, StatusType.STUN, 9, DamageType.MAGIC),
        new StatusCommand(StatusType.STUN, "me", GameSettings.PARRY_STUN_TICKS),
        new SummonCommand(BulletType.ARCANE_PULSE, "me", 12.5, -3, -0.7, 0.7),
        new SummonCommand(BulletType.ARCANE_PULSE, "zombie-1", 1, 2, 1, 0, 0, "me"),
        new CutCommand("me", 12.5, -3))) {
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
