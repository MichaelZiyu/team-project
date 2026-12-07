package game.interactor.gamemodel.entities.robots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entitystates.BreakFreeState;
import game.interactor.gamemodel.entitystates.DevourState;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.Altitude;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.commands.GrabCommand;
import game.interactor.outputdata.commands.SystemCommand;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The sandworm lurks until a player is very near, then grabs: its grab is the game's own
 * statuses together, which the player struggles out of with the shield key, or parries.
 */
class SandwormGrabTest {

  private Player player;
  private Sandworm worm;

  @BeforeEach
  void setUp() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setGround(Ground.FLAT);
    worm = new Sandworm("worm", new TextureFactory());
    worm.loadTexture();
    worm.setGround(Ground.FLAT);
    worm.setLocation(0, 0);
  }

  @AfterEach
  void tearDown() {
    InteractiveSystem.reset();
  }

  private void run(int ticks) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      for (Entity entity : new Entity[] {player, worm}) {
        entity.tick();
      }
      InteractiveSystem.tick();
    }
  }

  /** Runs until the player is grabbed, at most a few seconds. */
  private void runUntilGrabbed() {
    for (int i = 0; i < 1200 && !player.isGrabbed(); i++) {
      run(1);
    }
    assertTrue(player.isGrabbed(), "grabbed");
  }

  private void pressK() {
    player.raiseShield();
    player.lowerShield();
  }

  @Test
  void itBreathesStillBeyondFiveBlocksAndWithinThemComesStraightAtThePlayerUnderTheGround() {
    player.setLocation(GameSettings.SANDWORM_BREATHE_RANGE + 100, 0);
    run(120);
    assertEquals(Altitude.GROUND, worm.getAltitude());
    assertTrue(worm.getStateMachine().getAnimationName().startsWith("breathe"),
        worm.getStateMachine().getAnimationName());
    assertEquals(0, worm.getLocation()[0], 1e-9, "still");

    player.setLocation(GameSettings.SANDWORM_BREATHE_RANGE - 20, 0);
    run(40);
    assertEquals(Altitude.UNDERGROUND, worm.getAltitude(), "under the ground");
    assertTrue(worm.isConcealed());
    double before = player.getLocation()[0] - worm.getLocation()[0];
    run(30);
    assertTrue(player.getLocation()[0] - worm.getLocation()[0] < before - 30, "straight at them");

    for (int i = 0; i < 300 && worm.getAltitude() == Altitude.UNDERGROUND; i++) {
      run(1);
    }
    assertEquals(Altitude.GROUND, worm.getAltitude(), "out, close to them");
    assertTrue(Math.abs(player.getLocation()[0] - worm.getLocation()[0])
        <= GameSettings.SANDWORM_LURK_RANGE + GameSettings.SANDWORM_WALKING_SPEED * 2);
  }

  @Test
  void noMobGoesAfterAPlayerWithNoHpLeft() {
    player.getStats().setHp(0);
    player.setLocation(GameSettings.SANDWORM_BREATHE_RANGE - 100, 0);
    run(120);
    assertEquals(Altitude.GROUND, worm.getAltitude(), "breathes on, as if nobody were near");
    Creeper creeper = new Creeper("creeper", new TextureFactory());
    creeper.setGround(Ground.FLAT);
    creeper.setLocation(player.getLocation()[0] + 10, 0);
    for (int i = 0; i < 60; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      player.tick();
      creeper.tick();
      InteractiveSystem.tick();
    }
    assertTrue(creeper.getStats().getHp() > 0, "it does not burst on them");
  }

  @Test
  void whomItGrabsIsHeldInItsMouthGnawedAndBreaksFreeWithNinePressesOfK() {
    player.setLocation(80, 0);
    runUntilGrabbed();
    assertTrue(player.getStateMachine().isHeldInPlace(), "cannot move");
    assertFalse(player.getStateMachine().canAct(), "nor attack");
    assertFalse(player.getStateMachine().canUseShield(), "nor shield");
    run(2);
    double mouth = Math.hypot(player.getLocation()[0] - worm.getLocation()[0],
        player.getLocation()[1] - worm.getLocation()[1]);
    assertEquals(GameSettings.SANDWORM_MOUTH_REACH, mouth, 4, "held in its mouth, a tick behind it");

    double[] wormAt = worm.getLocation().clone();
    run(60);
    assertEquals(wormAt[0], worm.getLocation()[0], 1e-6, "it stays where it is as it holds");
    assertEquals(wormAt[1], worm.getLocation()[1], 1e-6);

    int hp = player.getStats().getHp();
    run(GameSettings.SANDWORM_GRAB_DAMAGE_EVERY_TICKS);
    assertEquals(hp - GameSettings.SANDWORM_GRAB_DAMAGE, player.getStats().getHp(),
        "gnawed, whatever the defense, once every half second");

    for (int i = 1; i < GameSettings.SANDWORM_GRAB_ESCAPE_PRESSES; i++) {
      pressK();
    }
    assertTrue(player.isGrabbed());
    assertEquals(8 / 9.0, player.getHold().getProgress(), 1e-9);
    player.raiseShield();
    player.raiseShield(); // Held down, it counts once.
    assertFalse(player.isGrabbed(), "free at the ninth press");
    assertFalse(player.getStateMachine().isHeldInPlace());
    assertTrue(player.getStateMachine().getStatuses().stream()
        .anyMatch(BreakFreeState.class::isInstance), "seen bursting free");
    player.lowerShield();

    double before = worm.getLocation()[0] - player.getLocation()[0];
    run(20);
    assertTrue(worm.getStateMachine().isStunned(), "thrown off, stunned");
    double after = worm.getLocation()[0] - player.getLocation()[0];
    assertTrue(Math.abs(after) > Math.abs(before) + 64, "thrown away from them");
  }

  @Test
  void aBoundPlayerIsGrabbedAndStillBoundOnceFreeIfTheBindHasNotRunOut() {
    int bind = 2 * GameSettings.SANDWORM_GRAB_TICKS;
    player.addStatus(StatusType.BIND.create(bind));
    player.setLocation(80, 0);
    runUntilGrabbed();
    int left = player.getStateMachine().getStatusTicksLeft(StatusType.BIND);
    assertTrue(left > 0 && left < bind, "the bind runs on as usual: " + left);
    run(30);
    assertEquals(left - 30, player.getStateMachine().getStatusTicksLeft(StatusType.BIND));
    for (int i = 0; i < GameSettings.SANDWORM_GRAB_ESCAPE_PRESSES; i++) {
      pressK();
    }
    assertFalse(player.isGrabbed(), "free of the grab");
    assertTrue(player.getStateMachine().getStatusTicksLeft(StatusType.BIND) > 0, "still bound");
    assertTrue(player.getStateMachine().isHeldInPlace());
  }

  @Test
  void boundBehindARaisedShieldTheShieldComesDownAndTheGrabHolds() {
    player.setLocation(80, 0);
    player.raiseShield();
    player.addStatus(StatusType.BIND.create(2 * GameSettings.SANDWORM_GRAB_TICKS));
    assertFalse(player.isShieldRaised(), "a bind keeps a shield down");
    assertFalse(player.isBlocking());
    runUntilGrabbed();
  }

  @Test
  void aParryTurnsTheGrabBack() {
    player.setLocation(80, 0);
    for (int i = 0; i < 400
        && !worm.getStateMachine().getAnimationName().startsWith("attack"); i++) {
      run(1);
    }
    run(GameSettings.SANDWORM_GRAB_WINDUP_TICKS / 2);
    player.raiseShield();
    run(GameSettings.SANDWORM_GRAB_WINDUP_TICKS);
    assertFalse(player.isGrabbed(), "parried");
    assertTrue(worm.getStateMachine().isStunned(), "and it is stunned");

    player.lowerShield();
    int stunned = 0;
    while (worm.getStateMachine().isStunned()) {
      run(1);
      stunned++;
      assertTrue(stunned < 1000);
    }
    for (int i = 0; i < GameSettings.SANDWORM_GRAB_COOLDOWN - 5; i++) {
      run(1);
      assertFalse(worm.getStateMachine().getAnimationName().startsWith("attack"),
          "its grab rests once the stun is over, tick " + i);
    }
    for (int i = 0; i < 60
        && !worm.getStateMachine().getAnimationName().startsWith("attack"); i++) {
      run(1);
    }
    assertTrue(worm.getStateMachine().getAnimationName().startsWith("attack"), "then it grabs");
  }

  private boolean rearing() {
    return worm.getStateMachine().getAnimationName().startsWith("attack");
  }

  @Test
  void aShieldRaisedBeforeItRearsUpKeepsTheGrabOffWithoutStunningIt() {
    player.setLocation(80, 0);
    for (int i = 0; i < 400
        && !worm.getStateMachine().getAnimationName().startsWith("emerge"); i++) {
      run(1);
    }
    player.raiseShield(); // Long before it rears up: past the parry, only blocking.
    for (int i = 0; i < 400 && !rearing(); i++) {
      run(1);
    }
    assertTrue(rearing());
    assertFalse(player.isParrying());
    assertTrue(player.isBlocking());
    run(GameSettings.SANDWORM_GRAB_WINDUP_TICKS + 5);
    assertFalse(player.isGrabbed(), "the shield keeps it off");
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertFalse(worm.getStateMachine().isStunned(), "only a parry stuns it");
  }

  @Test
  void aGrabThatMissesIsFollowedByItsWholeCooldownOnceItIsOver() {
    player.setLocation(80, 0);
    for (int i = 0; i < 400 && !rearing(); i++) {
      run(1);
    }
    assertTrue(rearing());
    double[] at = player.getLocation().clone();
    player.setLocation(at[0] + 3 * GameSettings.SANDWORM_GRAB_RANGE, at[1]); // Out of reach.
    for (int i = 0; i < 100 && rearing(); i++) {
      run(1);
    }
    assertFalse(player.isGrabbed(), "missed");
    player.setLocation(at[0], at[1]); // Back within reach the moment it is over.
    for (int i = 0; i < GameSettings.SANDWORM_GRAB_COOLDOWN - 5; i++) {
      run(1);
      assertFalse(rearing(), "it rests before the next grab, tick " + i);
    }
    for (int i = 0; i < 60 && !rearing(); i++) {
      run(1);
    }
    assertTrue(rearing(), "then it grabs again");
  }

  @Test
  void unfreedInTimeTheyAreSwallowedAndDieOnlyOnceTheSwallowIsOver() {
    player.setLocation(80, 0);
    runUntilGrabbed();
    run(GameSettings.SANDWORM_GRAB_TICKS - 5);
    assertTrue(player.getStats().getHp() >= 1, "gnawing never kills");
    assertFalse(player.isHidden());
    run(8);
    assertTrue(player.isHidden(), "swallowed: not seen");
    assertTrue(player.isConcealed());
    assertTrue(new MobGenerator().strays(List.of(player, worm)).isEmpty(),
        "the world keeps it while it swallows them");
    assertTrue(player.getStats().getHp() > 0, "not dead yet");
    assertEquals("swallow", worm.getStateMachine().getAnimationName());
    for (int i = 0; i < 10; i++) {
      pressK();
    }
    assertTrue(player.getStats().getHp() > 0 && player.isGrabbed(), "too late to break free");
    run(GameSettings.SANDWORM_SWALLOW_TICKS);
    assertEquals(0, player.getStats().getHp(), "dead once it is swallowed");
    assertTrue(new MobGenerator().strays(List.of(player, worm)).isEmpty(),
        "and while they are dead");
    assertTrue(player.isHidden(), "and not seen while dead");
    player.respawn();
    run(1);
    assertFalse(player.isHidden());
  }

  @Test
  void aSecondGrabStartsAfresh() {
    player.setLocation(80, 0);
    runUntilGrabbed();
    run(GameSettings.SANDWORM_GRAB_TICKS / 2);
    for (int i = 0; i < GameSettings.SANDWORM_GRAB_ESCAPE_PRESSES; i++) {
      pressK();
    }
    assertFalse(player.isGrabbed());
    run(40); // Thrown off.
    player.setLocation(worm.getLocation()[0] + 80, worm.getLocation()[1]);
    runUntilGrabbed();
    assertEquals(0, player.getHold().getProgress(), 1e-9);
    assertTrue(player.getHold().canStruggle());
    run(GameSettings.SANDWORM_GRAB_TICKS - 10);
    assertTrue(player.getStats().getHp() >= 1 && player.isGrabbed() && !player.isHidden(),
        "a whole six seconds again");
    assertTrue(player.getHold().canStruggle());
  }

  @Test
  void devouringTakesAllTheHpOnItsLastTickOnly() {
    player.setLocation(1000, 1000);
    player.addStatus(new DevourState(3));
    player.tick();
    player.tick();
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    player.tick();
    assertEquals(0, player.getStats().getHp());
    player.getStats().setHp(10);
    player.getStats().takeDamage(1);
    assertEquals(9, player.getStats().getHp(), "nothing of it left over");
  }

  @Test
  void everyStepOfAGrabIsToldToTheOtherComputers() {
    GrabCommand caught = new GrabCommand("worm", "me", Grab.SANDWORM_BITE,
        GrabCommand.Phase.CAUGHT);
    assertEquals(caught, SystemCommand.parse(caught.format()));
    assertEquals("p2", caught.rename("me", "p2").targetId());
  }
}
