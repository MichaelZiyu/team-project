package game.interactor.gamemodel.items.weapons;

import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.Vectors;
import game.interactor.gamemodel.entities.ChargeSpec;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entitystates.EntityStateMachine;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import java.awt.geom.Rectangle2D;

/**
 * A ranged weapon charged and aimed while its key is held, at the enemy it locks onto, or one
 * chosen with the movement keys and running, which {@link #fire fires} once let go of, if it is
 * charged by then: let go of earlier, it does nothing. It is aimed at enemies in the air first.
 * Charged in the air, its user hangs there meanwhile.
 */
public abstract class ChargedWeapon extends RangedWeapon {

  private final ChargeSpec charge;

  /**
   * Creates a charged weapon.
   *
   * @param sound the sound of striking with it, if it strikes
   * @param damage how much hp its strike takes away
   * @param range how far its strike reaches, in pixels
   * @param knockback how far its strike knocks its targets back, in pixels
   * @param attackInterval how many ticks its user waits after an attack is over
   * @param charge how it is charged
   */
  protected ChargedWeapon(
      Sound sound, int damage, int range, double knockback, int attackInterval,
      ChargeSpec charge) {
    super(sound, damage, range, knockback, attackInterval);
    this.charge = charge;
  }

  /** Returns how many ticks it takes to charge. */
  public int getChargeTicks() {
    return charge.ticks();
  }

  /** Starts charging it, if its user can act. */
  protected final boolean startCharging(Entity user, Runnable onCharged) {
    return user.startCharging(getName(), charge, onCharged);
  }

  @Override
  protected final void letGo(Entity user) {
    EntityStateMachine state = user.getStateMachine();
    double[] aim = state.getAim();
    Collidable target = state.getTarget();
    if (!state.releaseCharge()) {
      return;
    }
    // Straight across the picture, from where its user is drawn.
    Rectangle2D body = user.getSeenBox();
    InteractiveEntity enemy = target instanceof InteractiveEntity aimed ? aimed : null;
    if (enemy != null) {
      Rectangle2D there = enemy.getSeenBox();
      aim = Vectors.unit(body.getCenterX(), body.getCenterY(),
          there.getCenterX(), there.getCenterY());
    }
    fire(user, body.getCenterX(), body.getCenterY(), aim, enemy);
    afterFiring(user);
  }

  /**
   * Starts its user's wait once it has fired: by default its attack interval at once, as a
   * weapon swung does once its swing is over.
   */
  protected void afterFiring(Entity user) {
    startCooldown(user);
  }

  /**
   * Fires, charged, from its user's middle.
   *
   * @param way the way it is aimed, for a length of 1
   * @param target the enemy it is aimed at, or null for none
   */
  protected abstract void fire(
      Entity user, double x, double y, double[] way, InteractiveEntity target);

  /** Stops charging it, so that its user lets go of nothing. */
  @Override
  public void transform(Entity user) {
    user.getStateMachine().cancelCharge();
  }

  @Override
  public boolean isUsedRepeatedly() {
    return false;
  }
}
