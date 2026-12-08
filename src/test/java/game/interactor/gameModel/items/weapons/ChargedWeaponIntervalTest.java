package game.interactor.gamemodel.items.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.ChargeSpec;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.gamemodel.weather.Ground;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Every charged weapon makes its user wait its attack interval once it has fired. */
class ChargedWeaponIntervalTest {

  private static final int CHARGE_TICKS = 10;
  private static final int INTERVAL = 30;

  /** A bow, as far as its animations go, waiting {@link #INTERVAL} after each shot. */
  static final class ElectroBow extends ChargedWeapon {
    int shots;

    ElectroBow() {
      super(Sound.ELECTRO_BOW_FIRE, 1, 100, 0, INTERVAL,
          new ChargeSpec(CHARGE_TICKS, 0.5, 0, false));
    }

    @Override
    protected void wield(Entity user) {
      startCharging(user, () -> { });
    }

    @Override
    protected void fire(Entity user, double x, double y, double[] way,
        InteractiveEntity target) {
      shots++;
    }
  }

  private Player player;
  private ElectroBow bow;

  @BeforeEach
  void setUp() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.setGround(Ground.FLAT);
    player.setLocation(0, 0);
    bow = new ElectroBow();
  }

  @AfterEach
  void tearDown() {
    InteractiveSystem.reset();
  }

  private void run(int ticks) {
    for (int i = 0; i < ticks; i++) {
      InteractiveSystem.execute(InteractiveSystem.getCommands());
      player.tick();
      bow.tick();
      InteractiveSystem.tick();
    }
  }

  /** Charges and shoots, and returns how long the shot is still under way, in ticks. */
  private int chargeAndShoot() {
    bow.use(player);
    run(CHARGE_TICKS + 1);
    bow.release(player);
    return player.getStateMachine().getActionTicksLeft();
  }

  @Test
  void onceItHasFiredItsUserWaitsItsAttackIntervalBeforeChargingItAgain() {
    int shot = chargeAndShoot();
    assertEquals(1, bow.shots);
    assertEquals(1, bow.getCooldownLeft(player), 1e-9, "the whole wait ahead");
    run(shot + INTERVAL - 1);
    assertTrue(bow.getCooldownLeft(player) > 0, "the shot, then the whole interval");
    bow.use(player);
    assertFalse(player.getStateMachine().getChargeProgress() > 0, "too soon to charge");
    run(1);
    assertEquals(0, bow.getCooldownLeft(player), 1e-9);
    chargeAndShoot();
    assertEquals(2, bow.shots);
    assertTrue(bow.getCooldownLeft(player) > 0);
  }
}
