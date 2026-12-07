package game.interactor.gamemodel.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entitystates.BindState;
import game.interactor.gamemodel.entitystates.InWaterState;
import game.interactor.gamemodel.entitystates.NegativeStatus;
import game.interactor.gamemodel.entitystates.PositiveStatus;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.entitystates.SystemStatus;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Purifying, being bound and being drained. */
class StatusTest {

  private Player player;

  @BeforeEach
  void startWithTheStartingItems() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.takeStartingItems();
    player.setGround(Ground.FLAT);
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private void run(int ticks) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      player.tick();
      InteractiveSystem.tick();
    }
  }

  private List<StatusState> statuses() {
    return player.getStateMachine().getStatuses();
  }

  @Test
  void stunBindDrainBurnAndShockAreHarmfulAndTheOthersAreNot() {
    for (StatusType type : StatusType.values()) {
      boolean harmful = type == StatusType.STUN || type == StatusType.BIND
          || type == StatusType.DRAIN || type == StatusType.BURN || type == StatusType.SHOCK;
      assertEquals(harmful, type.create(1).isHarmful(), type.name());
    }
  }

  @Test
  void burningPlayerRunsAboutFastLosingHpAndCanNeitherActNorShield() {
    player.takeUp(WeaponKind.MELEE, 0);
    player.addStatus(StatusType.BURN.create(GameSettings.SPEAR_BURN_TICKS));
    player.attack();
    player.raiseShield();
    double[] start = player.getLocation().clone();
    double fastest = 0;
    double[] last = start;
    for (int i = 0; i < GameSettings.BURN_TICKS_PER_HP * 2; i++) {
      run(1);
      double[] now = player.getLocation().clone();
      fastest = Math.max(fastest, Math.hypot(now[0] - last[0], now[1] - last[1]));
      last = now;
    }
    assertEquals(GameSettings.PLAYER_HP - 2, player.getStats().getHp(), "one hp each half second");
    assertFalse(player.getStateMachine().canAct());
    assertFalse(player.getStateMachine().canUseShield());
    assertTrue(Math.hypot(last[0] - start[0], last[1] - start[1]) > 0,
        "it runs without being asked");
    double running = GameSettings.PLAYER_WALKING_SPEED * GameSettings.PLAYER_RUN_COEFFICIENT;
    assertEquals(running * (1 + GameSettings.BURN_SPEED_BONUS), fastest, 1e-6,
        "faster than it can run");

    run(GameSettings.SPEAR_BURN_TICKS);
    double[] stopped = player.getLocation().clone();
    run(5);
    assertEquals(stopped[0], player.getLocation()[0], 1e-9, "it stops once the fire is out");
  }

  /** Flat ground, all water. */
  private static final Ground WATER = new Ground() {
    @Override
    public int heightAt(int blockX, int blockY) {
      return 0;
    }

    @Override
    public boolean isWater(int blockX, int blockY) {
      return true;
    }
  };

  private double stepRight() {
    double before = player.getLocation()[0];
    run(1);
    return player.getLocation()[0] - before;
  }

  private long inWater() {
    return statuses().stream().filter(InWaterState.class::isInstance).count();
  }

  @Test
  void statusesAreTheGamesOwnHarmfulOrHelpful() {
    assertTrue(new InWaterState(1) instanceof SystemStatus);
    assertFalse(new InWaterState(1).isHarmful());
    assertTrue(StatusType.BURN.create(GameSettings.SPEAR_BURN_TICKS) instanceof NegativeStatus);
    assertTrue(StatusType.PURIFY.create(GameSettings.PARRY_REWARD_TICKS) instanceof PositiveStatus);
  }

  @Test
  void playerInWaterWalksSlowerOnlyWhileInIt() {
    player.getStateMachine().startMovingRight();
    run(3);
    double walking = GameSettings.PLAYER_WALKING_SPEED;
    assertEquals(walking, stepRight(), 1e-9);

    player.setGround(WATER);
    run(2);
    for (int i = 0; i < 30; i++) {
      assertEquals(walking * (1 - GameSettings.IN_WATER_SLOWDOWN), stepRight(), 1e-9);
      assertEquals(1, inWater(), "one at a time, given again every tick");
    }

    player.setGround(Ground.FLAT);
    run(1); // The tick it leaves the water.
    assertEquals(0, inWater(), "gone the tick it is out");
    assertEquals(walking, stepRight(), 1e-9, "its own speed back, all of it");
  }

  @Test
  void statusesAddTheirSharesOfSpeedAndEachTakesOnlyItsOwnAway() {
    player.setGround(WATER);
    player.addStatus(StatusType.BURN.create(GameSettings.SPEAR_BURN_TICKS));
    run(2);
    double both = 1 + GameSettings.BURN_SPEED_BONUS - GameSettings.IN_WATER_SLOWDOWN;
    assertEquals(both, player.getStatusSpeedCoefficient(), 1e-9);
    player.addStatus(StatusType.PURIFY.create(GameSettings.PARRY_REWARD_TICKS));
    assertEquals(1 - GameSettings.IN_WATER_SLOWDOWN, player.getStatusSpeedCoefficient(), 1e-9,
        "the fire's share alone is gone");
    assertEquals(1, inWater(), "purifying leaves the game's own be");
    player.setGround(Ground.FLAT);
    run(1);
    assertEquals(1, player.getStatusSpeedCoefficient(), 1e-9);
  }

  @Test
  void purifyingTakesEveryHarmfulStatusAwayButNotTheGamesOwn() {
    player.addStatus(StatusType.STUN.create(GameSettings.PARRY_STUN_TICKS));
    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    player.addStatus(StatusType.DRAIN.create(GameSettings.DARK_BOLT_STATUS_TICKS));
    player.addStatus(StatusType.INVINCIBLE.create(GameSettings.INVINCIBLE_TICKS));
    player.addStatus(StatusType.PURIFY.create(GameSettings.PARRY_REWARD_TICKS));
    assertEquals(2, statuses().size(), statuses().toString());
    assertTrue(statuses().stream().noneMatch(StatusState::isHarmful));
    assertTrue(player.isInvincible());

    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    assertTrue(statuses().stream().noneMatch(StatusState::isHarmful), "none stays on");
    run(GameSettings.PARRY_REWARD_TICKS + 1);
    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    assertTrue(statuses().stream().anyMatch(BindState.class::isInstance), "once it is over");
  }

  @Test
  void boundPlayerCannotWalkJumpOrShieldButTurnsAndAttacks() {
    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    player.startMovingRight();
    player.jump();
    run(10);
    assertEquals(0, player.getLocation()[0]);
    assertEquals(0, player.getElevation());

    player.raiseShield();
    assertFalse(player.isParrying());
    player.lowerShield();

    player.takeUp(WeaponKind.MELEE, 0);
    player.attack();
    assertEquals("attackright-sword", player.getStateMachine().getAnimationName(),
        "turned right, and attacks");
  }

  @Test
  void boundPlayerIsFreeAgainAfterThreeSeconds() {
    player.addStatus(StatusType.BIND.create(GameSettings.BAT_WEB_STATUS_TICKS));
    run(GameSettings.BAT_WEB_STATUS_TICKS + 1);
    player.startMovingRight();
    run(10);
    assertTrue(player.getLocation()[0] > 0);
  }

  @Test
  void drainTakesAnHpEverySecondForFiveSeconds() {
    player.addStatus(StatusType.DRAIN.create(GameSettings.DARK_BOLT_STATUS_TICKS));
    run(3 * GameSettings.DRAIN_TICKS_PER_HP + 1);
    assertEquals(GameSettings.PLAYER_HP - 3, player.getStats().getHp());
    run(GameSettings.DARK_BOLT_STATUS_TICKS);
    assertEquals(
        GameSettings.PLAYER_HP - GameSettings.DARK_BOLT_STATUS_TICKS / GameSettings.DRAIN_TICKS_PER_HP,
        player.getStats().getHp());
  }

  @Test
  void anInvinciblePlayerIsNotDrained() {
    player.addStatus(StatusType.INVINCIBLE.create(10 * GameSettings.DRAIN_TICKS_PER_HP));
    player.addStatus(StatusType.DRAIN.create(GameSettings.DARK_BOLT_STATUS_TICKS));
    run(2 * GameSettings.DRAIN_TICKS_PER_HP + 1);
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
  }
}
