package game.interactor.gameModel.entities.robots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Mark;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entityStates.BindState;
import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.weather.Ground;
import game.interactor.inputData.WorldState;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The mobs of the plains, the desert and the mountains, besides zombies and creepers. */
class NewMobsTest {

  private Player player;

  @BeforeEach
  void startWithOnlyThePlayer() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setGround(Ground.FLAT);
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private static <T extends Mob> T at(T mob, double x, double y) {
    mob.setLocation(x, y);
    mob.setGround(Ground.FLAT);
    return mob;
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

  @Test
  void aSlimeHopsOnceEveryThreeSeconds() {
    player.setLocation(0, 0);
    // Within its sight, so that it hops after the player rather than about at random.
    Slime slime = at(new Slime("slime", new TextureFactory()), GameSettings.SLIME_SIGHT_RANGE - 50, 0);
    int hops = 0;
    boolean wasUp = false;
    for (int i = 0; i < 3 * GameSettings.SLIME_HOP_TICKS; i++) {
      run(1, player, slime);
      boolean up = slime.getElevation() > 0;
      if (up && !wasUp) {
        hops++;
      }
      wasUp = up;
    }
    assertEquals(3, hops);
  }

  @Test
  void aSlimeKilledSplitsIntoFourSmallSlimesUnlessItWasStunned() {
    Slime slime = at(new Slime("slime", new TextureFactory()), 0, 0);
    slime.getStats().setHp(0);
    slime.updateDead();
    List<Mob.Offspring> young = slime.takeOffspring();
    assertEquals(GameSettings.SLIME_SPLIT_COUNT, young.size());
    assertTrue(young.stream().allMatch(one -> one.type() == EntityType.SMALL_SLIME));
    slime.updateDead();
    assertTrue(slime.takeOffspring().isEmpty(), "only once");

    Slime stunned = at(new Slime("stunned", new TextureFactory()), 0, 0);
    stunned.addStatus(StatusType.STUN.create());
    stunned.getStats().setHp(0);
    stunned.updateDead();
    assertTrue(stunned.takeOffspring().isEmpty());
  }

  @Test
  void aSmallSlimeSplitsNoFurtherAndIsWorthNothing() {
    SmallSlime small = new SmallSlime("small", new TextureFactory());
    assertEquals(GameSettings.SMALL_SLIME_HP, small.getStats().getHp());
    small.getStats().setHp(0);
    small.updateDead();
    assertTrue(small.takeOffspring().isEmpty());
    assertEquals(0, small.getKillExp());
  }

  @Test
  void aFissionBeastTearsIntoEightMaggotsOnlyWhenAPlayerComesNear() {
    FissionBeast near = at(new FissionBeast("near", new TextureFactory()),
        GameSettings.FISSION_BEAST_SIGHT_RANGE - 20, 0);
    FissionBeast far = at(new FissionBeast("far", new TextureFactory()),
        0, GameSettings.FISSION_BEAST_SIGHT_RANGE + 300);
    run(200, player, near, far);
    List<Mob.Offspring> maggots = near.takeOffspring();
    assertEquals(GameSettings.FISSION_BEAST_MAGGOTS, maggots.size());
    assertTrue(maggots.stream().allMatch(one -> one.type() == EntityType.MAGGOT));
    assertEquals(0, near.getStats().getHp());
    assertTrue(far.takeOffspring().isEmpty());
    assertEquals(GameSettings.FISSION_BEAST_HP, far.getStats().getHp());
  }

  @Test
  void aSandwormBreathesWhilePlayersAreFarHidesNearerAndComesOutClose() {
    Sandworm worm = at(new Sandworm("worm", new TextureFactory()), 0, 0);
    player.setLocation(GameSettings.SANDWORM_BREATHE_RANGE + 200, 0);
    run(120, player, worm);
    assertEquals(Altitude.GROUND, worm.getAltitude());
    assertTrue(worm.getStateMachine().getAnimationName().startsWith("breathe"),
        worm.getStateMachine().getAnimationName());

    player.setLocation(worm.getLocation()[0]
        + (GameSettings.SANDWORM_BREATHE_RANGE + GameSettings.SANDWORM_HUNT_RANGE) / 2.0, 0);
    run(60, player, worm);
    assertEquals(Altitude.UNDERGROUND, worm.getAltitude());
    assertTrue(worm.isConcealed());
    assertTrue(worm.getStateMachine().getAnimationName().endsWith("-burrowed"),
        worm.getStateMachine().getAnimationName());

    player.setLocation(worm.getLocation()[0] + GameSettings.SANDWORM_HUNT_RANGE / 2.0, 0);
    run(60, player, worm);
    assertEquals(Altitude.GROUND, worm.getAltitude());
  }

  @Test
  void aLaserSniperAimsLocksAndThenFiresThroughThePlayer() {
    LaserSniper sniper = at(new LaserSniper("sniper", new TextureFactory()), 0, 0);
    player.setLocation(400, 0);
    List<Mark.Kind> seen = new ArrayList<>();
    List<Integer> when = new ArrayList<>();
    for (int i = 0; i < 400 && !seen.contains(Mark.Kind.BEAM); i++) {
      run(1, player, sniper);
      Mark mark = sniper.getMark();
      if (mark != null && (seen.isEmpty() || seen.get(seen.size() - 1) != mark.kind())) {
        seen.add(mark.kind());
        when.add(i);
      }
    }
    assertEquals(List.of(Mark.Kind.AIM, Mark.Kind.LOCK, Mark.Kind.BEAM), seen);
    assertTrue(Math.abs(when.get(1) - when.get(0) - GameSettings.LASER_SNIPER_AIM_TICKS) <= 1,
        "aims for two seconds: " + when);
    assertTrue(Math.abs(when.get(2) - when.get(1) - GameSettings.LASER_SNIPER_LOCK_TICKS) <= 1,
        "fires 0.7 seconds after locking: " + when);
    run(2, player, sniper);
    assertEquals(
        GameSettings.PLAYER_HP - (GameSettings.LASER_SNIPER_ATTACK - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp());
    run(10, player, sniper);
    assertTrue(player.getLocation()[0] > 400, "thrown back");
  }

  @Test
  void aLaserSniperKeepsHerDistanceWhileHerRifleCoolsDown() {
    LaserSniper sniper = at(new LaserSniper("sniper", new TextureFactory()), 0, 0);
    player.setLocation(400, 0);
    for (int i = 0; i < 400 && sniper.getMark() == null
        || sniper.getMark() != null && sniper.getMark().kind() != Mark.Kind.BEAM; i++) {
      run(1, player, sniper);
    }
    run(GameSettings.LASER_SNIPER_BEAM_TICKS + 2, player, sniper);

    double[] at = sniper.getLocation().clone();
    player.setLocation(at[0] + 3 * 64, at[1]);
    run(60, player, sniper);
    assertTrue(sniper.getLocation()[0] < at[0] - 30, "backs away from a player too near");

    at = sniper.getLocation().clone();
    player.setLocation(at[0] + 12 * 64, at[1]);
    run(60, player, sniper);
    assertTrue(sniper.getLocation()[0] > at[0] + 30, "comes nearer a player too far");

    at = sniper.getLocation().clone();
    player.setLocation(at[0] + 9 * 64, at[1]);
    run(60, player, sniper);
    assertEquals(at[0], sniper.getLocation()[0], 5,
        "and stays where she shoots best from, once a step she was taking ends");
  }

  @Test
  void aShadowMageComesNearerAPlayerTooFarAndBacksAwayFromOneTooNear() {
    ShadowMage mage = at(new ShadowMage("mage", new TextureFactory()), 0, 0);
    player.setLocation(6 * 64, 0);
    run(400, player, mage); // Past her shadow's thrust.

    double[] at = mage.getLocation().clone();
    player.setLocation(at[0] + 10 * 64, at[1]);
    run(60, player, mage);
    assertTrue(mage.getLocation()[0] > at[0] + 30, "comes nearer a player too far");

    at = mage.getLocation().clone();
    player.setLocation(at[0] + 2 * 64, at[1]);
    run(60, player, mage);
    assertTrue(mage.getLocation()[0] < at[0] - 30, "backs away from a player too near");
  }

  @Test
  void aLaserSniperStopsAimingAtWhoeverLeavesHerSight() {
    LaserSniper sniper = at(new LaserSniper("sniper", new TextureFactory()), 0, 0);
    player.setLocation(400, 0);
    run(60, player, sniper);
    player.setLocation(GameSettings.LASER_SNIPER_SIGHT_RANGE + 500, 0);
    run(GameSettings.LASER_SNIPER_AIM_TICKS + GameSettings.LASER_SNIPER_LOCK_TICKS, player, sniper);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
  }

  @Test
  void statusesLastTwiceAsLongOnALaserSniper() {
    player.setLocation(1e6, 0);
    LaserSniper sniper = at(new LaserSniper("sniper", new TextureFactory()), 0, 0);
    sniper.addStatus(StatusType.STUN.create());
    run(GameSettings.STUN_TICKS + 1, player, sniper);
    assertTrue(sniper.getStateMachine().isStunned());
    run(GameSettings.STUN_TICKS, player, sniper);
    assertFalse(sniper.getStateMachine().isStunned());
  }

  @Test
  void aBatFliesOutOfReachOfSwordsAndBindsThePlayerWithItsWeb() {
    Bat bat = at(new Bat("bat", new TextureFactory()), 300, 0);
    run(2, bat);
    assertEquals(Altitude.AIR, bat.getAltitude());

    boolean bound = false;
    for (int i = 0; i < 400 && !bound; i++) {
      run(1, player, bat);
      bound = player.getStateMachine().getStatuses().stream()
          .anyMatch(BindState.class::isInstance);
    }
    assertTrue(bound);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.BAT_ATTACK - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp());
    run(GameSettings.BAT_ATTACK_COOLDOWN - 60, player, bat);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.BAT_ATTACK - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp(),
        "no second web before its cooldown is over");
  }

  /** Runs until a bat's web is out, and returns it. */
  private Bullet spitWeb(Bat bat) {
    for (int i = 0; i < 2 * GameSettings.BAT_DECIDE_TICKS; i++) {
      run(1, player, bat);
      for (Bullet bullet : InteractiveSystem.getBullets()) {
        if (bullet.getType() == BulletType.WEB) {
          return bullet;
        }
      }
    }
    throw new AssertionError("no web");
  }

  private boolean isBound() {
    return player.getStateMachine().getStatuses().stream().anyMatch(BindState.class::isInstance);
  }

  @Test
  void aBatsWebGoesAfterThePlayerWhileTheyAreInTheBatsReach() {
    Bat bat = at(new Bat("bat", new TextureFactory()), 300, 0);
    spitWeb(bat);
    player.setLocation(0, 150); // Out of its first way.
    for (int i = 0; i < GameSettings.BAT_WEB_LIFE_TICKS && !isBound(); i++) {
      run(1, player);
    }
    assertTrue(isBound(), "it turned after them");
  }

  @Test
  void aBatsWebGoesAfterThePlayerEvenOutOfTheBatsReach() {
    Bat bat = at(new Bat("bat", new TextureFactory()), 300, 0);
    spitWeb(bat);
    player.setLocation(300, GameSettings.BAT_SHOOT_RANGE + 200); // Behind the bat, out of reach.
    for (int i = 0; i < GameSettings.BAT_WEB_LIFE_TICKS && !isBound(); i++) {
      run(1, player);
    }
    assertTrue(isBound(), "it turned all the way after them");
  }

  @Test
  void aBatsWebThatHitsNoOneVanishesAfterThreeSeconds() {
    Bat bat = at(new Bat("bat", new TextureFactory()), 300, 0);
    Bullet web = spitWeb(bat);
    player.setLocation(300, 1e5); // Too far to catch.
    run(GameSettings.BAT_WEB_LIFE_TICKS - 2, player);
    assertFalse(isBound());
    assertFalse(web.isOver(), "it flew on past where it was aimed");
    run(2, player);
    assertTrue(web.isOver());
  }

  @Test
  void aBatDartsFastToPlacesItPicksAndHangsBetween() {
    player.setLocation(1e6, 0);
    Bat bat = at(new Bat("bat", new TextureFactory()), 0, 0);
    double fastest = 0;
    int still = 0;
    for (int i = 0; i < 10 * GameSettings.BAT_DECIDE_TICKS; i++) {
      double[] before = bat.getLocation().clone();
      run(1, bat);
      double step = Math.hypot(bat.getLocation()[0] - before[0], bat.getLocation()[1] - before[1]);
      fastest = Math.max(fastest, step);
      still += step == 0 ? 1 : 0;
    }
    assertTrue(fastest > GameSettings.ZOMBIE_WALKING_SPEED * 1.5, "fast: " + fastest);
    assertTrue(fastest <= GameSettings.BAT_DART_SPEED * Math.sqrt(2) + 1e-9, "" + fastest);
    assertTrue(still > GameSettings.BAT_DECIDE_TICKS, "it hangs a while too");
  }

  @Test
  void everyDartOfABatTakesItFiveBlocksAwayAtLeast() {
    for (double[] seen : new double[][] {{0, 0}, {1e6, 0}}) { // Near a player, and alone.
      player.setLocation(seen[0], seen[1]);
      Bat bat = at(new Bat("bat", new TextureFactory()), 300, 0);
      double[] start = null;
      int darts = 0;
      for (int i = 0; i < 20 * GameSettings.BAT_DECIDE_TICKS; i++) {
        double[] before = bat.getLocation().clone();
        run(1, bat);
        boolean moved = !java.util.Arrays.equals(before, bat.getLocation());
        if (moved && start == null) {
          start = before;
        } else if (!moved && start != null) {
          double dart = Math.hypot(bat.getLocation()[0] - start[0],
              bat.getLocation()[1] - start[1]);
          assertTrue(dart >= GameSettings.BAT_MIN_DART - 1e-6, "dart of " + dart);
          start = null;
          darts++;
        }
      }
      assertTrue(darts > 3, "it darts: " + darts);
    }
  }

  @Test
  void aBatSeeingAPlayerDartsAroundThemNeitherNearNorFarAndStaysPutBetween() {
    Bat bat = at(new Bat("bat", new TextureFactory()), 300, 0);
    player.setCollidable(true);
    int moving = 0;
    int ticks = 20 * GameSettings.BAT_DECIDE_TICKS;
    for (int i = 0; i < ticks; i++) {
      double[] before = bat.getLocation().clone();
      run(1, bat);
      boolean moved = Math.hypot(bat.getLocation()[0] - before[0],
          bat.getLocation()[1] - before[1]) > 0;
      moving += moved ? 1 : 0;
      if (!moved && bat.getStateMachine().canAct()) {
        double away = Math.hypot(bat.getLocation()[0], bat.getLocation()[1]);
        assertTrue(away <= GameSettings.BAT_KEEP_FAR + GameSettings.BAT_DART_SPEED * 2,
            "not far: " + away);
      }
    }
    assertTrue(moving < ticks / 2, "it darts in short bursts, not all the time: " + moving);
  }

  @Test
  void aGolemWindsUpAndThenSlamsForItsFullAttack() {
    Golem golem = at(new Golem("golem", new TextureFactory()), 60, 0);
    run(GameSettings.GOLEM_WINDUP_TICKS - 2, player, golem);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp(), "still winding up");
    double[] before = golem.getLocation().clone();
    run(20, player, golem);
    assertEquals(GameSettings.PLAYER_HP - (GameSettings.GOLEM_ATTACK - GameSettings.PLAYER_DEFENSE),
        player.getStats().getHp());
    assertEquals(before[0], golem.getLocation()[0], 1, "it stands while it slams");
  }

  @Test
  void aShadowMagesShadowComesBeforeSheDoes() {
    player.getStats().setHp(10_000);
    ShadowMage mage = at(new ShadowMage("mage", new TextureFactory()), 500, 0);
    boolean shadow = false;
    double nearest = Double.MAX_VALUE;
    for (int i = 0; i < GameSettings.SHADOW_MAGE_SKILL_COOLDOWN + 600; i++) {
      run(1, player, mage);
      Mark mark = mage.getMark();
      shadow |= mark != null && mark.kind() == Mark.Kind.SHADOW;
      if (shadow) {
        nearest = Math.min(nearest, mage.distanceTo(player));
      }
    }
    assertTrue(shadow, "her shadow appeared");
    assertTrue(nearest < GameSettings.SHADOW_MAGE_THRUST_RANGE + 64, "then she came: " + nearest);
  }

  @Test
  void aShadowMagesThrustShowsHowFarAndWideItHitsUntilSheIsBack() {
    player.getStats().setHp(10_000);
    ShadowMage mage = at(new ShadowMage("mage", new TextureFactory()), 500, 0);
    Mark thrust = null;
    boolean goneAfter = false;
    for (int i = 0; i < GameSettings.SHADOW_MAGE_SKILL_COOLDOWN + 600 && !goneAfter; i++) {
      run(1, player, mage);
      Mark mark = mage.getMark();
      if (mark != null && mark.kind() == Mark.Kind.THRUST) {
        thrust = mark;
      }
      goneAfter = thrust != null && mark == null;
    }
    assertTrue(thrust != null, "her thrust was shown");
    assertTrue(goneAfter, "and is no more once she is back");
    assertTrue(10_000 - GameSettings.SHADOW_MAGE_THRUST_DAMAGE >= player.getStats().getHp(),
        "it hit the player, who stood still");
    double across = Math.min(GameSettings.PLAYER_WIDTH, GameSettings.PLAYER_HEIGHT);
    assertTrue(thrust.width() >= across + 2 * GameSettings.SHADOW_MAGE_THRUST_SPREAD,
        "as wide as she is, and as wide again to each side as it spreads: " + thrust.width());
  }

  @Test
  void aShadowMagesThrustReachesFarAheadAndToEachSide() {
    ShadowMage mage = at(new ShadowMage("mage", new TextureFactory()), 0, 0);
    var area = mage.getAttack().area(mage, Direction.RIGHT);
    double front = GameSettings.PLAYER_WIDTH / 2.0;
    assertEquals(front + GameSettings.SHADOW_MAGE_THRUST_RANGE, area.getMaxX(), 1e-9);
    assertEquals(-GameSettings.SHADOW_MAGE_THRUST_SPREAD, area.getMinY(), 1e-9);
    assertEquals(GameSettings.PLAYER_HEIGHT + GameSettings.SHADOW_MAGE_THRUST_SPREAD,
        area.getMaxY(), 1e-9);

    var up = mage.getAttack().area(mage, Direction.UP);
    assertEquals(-front - GameSettings.SHADOW_MAGE_THRUST_SPREAD, up.getMinX(), 1e-9);
    assertEquals(GameSettings.PLAYER_HEIGHT + GameSettings.SHADOW_MAGE_THRUST_RANGE,
        up.getMaxY(), 1e-9);
    assertEquals(0, up.getMinY(), 1e-9, "not behind her");
  }

  @Test
  void aCreeperWearsTheSkinOfAPlayer() {
    Set<Skin> worn = new HashSet<>();
    for (int i = 0; i < 100; i++) {
      worn.add(new Creeper("creeper " + i, new TextureFactory()).getSkin());
    }
    assertFalse(worn.contains(null));
    assertEquals(Set.of(Skin.values()), worn);
  }

  @Test
  void aMobsMarkAndACreepersSkinReachTheOtherPlayers() {
    LaserSniper sniper = at(new LaserSniper("sniper", new TextureFactory()), 0, 0);
    sniper.showMark(new Mark(Mark.Kind.LOCK, -12.5, 3e-5, 64.0));
    ShadowMage mage = at(new ShadowMage("mage", new TextureFactory()), 0, 0);
    mage.showMark(new Mark(Mark.Kind.THRUST, 180.5, 32, 0, 120));
    Creeper creeper = at(new Creeper("creeper", new TextureFactory()), 0, 0);
    Skin skin = Arrays.stream(Skin.values()).filter(one -> one != Skin.DEFAULT).findFirst()
        .orElseThrow();
    creeper.setSkin(skin);
    Bat bat = at(new Bat("bat", new TextureFactory()), 0, 0);
    run(30, bat);
    WorldState state = new WorldState();
    state.addEntity(sniper);
    state.addEntity(mage);
    state.addEntity(creeper);
    state.addEntity(bat);
    assertEquals(sniper.getMark(),
        WorldState.parse((String) state.getState().get("sniper")).mark());
    assertEquals(mage.getMark(), WorldState.parse((String) state.getState().get("mage")).mark(),
        "how wide too");
    assertEquals(skin, WorldState.parse((String) state.getState().get("creeper")).skin());
    Double flying = WorldState.parse((String) state.getState().get("bat")).elevation();
    assertTrue(flying != null && flying > 0, "a bat is seen in the air");
  }

  @Test
  void aSnipersLineReachesHerTargetOnTheTerraceItStandsOn() {
    player.setGround((blockX, blockY) -> 2);
    player.setLocation(400, 0);
    run(2, player);
    assertTrue(player.getElevation() > 0, "on a terrace");
    LaserSniper sniper = at(new LaserSniper("sniper", new TextureFactory()), 0, 0);
    Mark aim = null;
    Mark lock = null;
    for (int i = 0; i < 400 && lock == null; i++) {
      run(1, player, sniper);
      Mark mark = sniper.getMark();
      aim = mark != null && mark.kind() == Mark.Kind.AIM ? mark : aim;
      lock = mark != null && mark.kind() == Mark.Kind.LOCK ? mark : null;
    }
    assertEquals(player.getElevation(), aim.height(), 1e-9, "drawn up to where she is drawn");
    double toPlayer = Math.hypot(aim.x() - sniper.getBox().getCenterX(),
        aim.y() - sniper.getBox().getCenterY());
    assertEquals(player.getElevation() * GameSettings.LASER_SNIPER_SIGHT_RANGE / toPlayer,
        lock.height(), 1, "and straight on through her, as far as it reaches");
  }
}

