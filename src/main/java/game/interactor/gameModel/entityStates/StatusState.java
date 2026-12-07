package game.interactor.gamemodel.entitystates;

import java.io.Serializable;

/**
 * Something affecting an entity for a while, whatever else it does. Each kind overrides what it
 * changes; by default it changes nothing. Every status is one of three sorts:
 *
 * <ul>
 *   <li>{@link NegativeStatus}: harm someone put on the entity, such as a stun, which being
 *       purified ({@link #purifies}) takes away and keeps off;</li>
 *   <li>{@link PositiveStatus}: a boon, such as being invincible;</li>
 *   <li>{@link SystemStatus}: the game's own rules, such as being slowed in water or held still
 *       behind a raised shield, which nothing lifts but the game.</li>
 * </ul>
 *
 * <p>How fast the entity moves is changed by every status together: each adds its {@link
 * #getSpeedBonus share} to one coefficient, which starts at 1.
 */
public abstract sealed class StatusState implements Serializable
    permits NegativeStatus, PositiveStatus, SystemStatus {
  private static final long serialVersionUID = 1L;

  private int remainingTicks;

  /** Whether the entity had no hp left while under it, and has some again since. */
  private boolean revived;
  private boolean sawNoHp;

  /**
   * Creates the status.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  protected StatusState(int durationTicks) {
    this.remainingTicks = durationTicks;
  }

  /**
   * Makes the status last longer, or shorter, from now: what is left of it times a factor.
   *
   * @param factor how many times as long it lasts; 2 for twice as long
   */
  public final void lengthen(double factor) {
    remainingTicks = (int) Math.round(remainingTicks * factor);
  }

  final void tick() {
    remainingTicks--;
  }

  /** Returns how many more ticks the status lasts. */
  public final int getRemainingTicks() {
    return remainingTicks;
  }

  /** Returns whether it is over: it ran out, or it ends once revived and the entity was. */
  public final boolean isOver() {
    return remainingTicks <= 0 || revived;
  }

  /** Notes how much hp the entity has, which a status that ends once revived goes by. */
  final void observeHp(int hp) {
    if (hp <= 0) {
      sawNoHp = true;
    } else if (sawNoHp && endsOnRevival()) {
      revived = true;
    }
  }

  /** Returns whether it ends once the entity, having had no hp left, has some again. */
  public boolean endsOnRevival() {
    return false;
  }

  /** Returns whether this is harm that someone put on the entity, which purifying takes away. */
  public abstract boolean isHarmful();

  /** Returns whether the entity is purified: no harmful status can stay on it. */
  public boolean purifies() {
    return false;
  }

  /** Returns whether the entity cannot raise its shield, nor parry with one already raised. */
  public boolean preventsShielding() {
    return false;
  }

  /**
   * Returns how much hp the entity loses this tick, which may be a part of one. Asked once a
   * tick, before the status counts the tick down.
   */
  public double getHpLossPerTick() {
    return 0;
  }

  /**
   * Returns whether what it takes away always leaves the entity some hp: its harm never kills,
   * whatever else it is under.
   */
  public boolean sparesLife() {
    return false;
  }

  /** Returns whether the entity is not seen at all, such as while swallowed. */
  public boolean hidesBody() {
    return false;
  }

  /**
   * Returns where the entity is kept, whatever else moves it, such as in a mouth holding it;
   * null if it is not. Asked once a tick.
   *
   * @return the middle of its feet, in world pixels, or null
   */
  public double[] getAnchor() {
    return null;
  }

  /** Returns whether the entity cannot walk or jump. */
  public boolean preventsMoving() {
    return false;
  }

  /**
   * Returns whether the entity cannot attack, nor start charging a weapon: whenever it cannot act,
   * and maybe otherwise, as just after a knockback, while it can still raise a shield.
   */
  public boolean preventsAttacking() {
    return preventsActing();
  }

  /** Returns whether the entity cannot run: whenever it cannot move, and maybe otherwise. */
  public boolean preventsRunning() {
    return preventsMoving();
  }

  /** Returns whether the entity cannot jump: whenever it cannot move, and maybe otherwise. */
  public boolean preventsJumping() {
    return preventsMoving();
  }

  /**
   * Returns which way the entity is driven to run, whatever it is asked to do; null if it is
   * not. Asked once a tick.
   *
   * @param facing the way the entity faces
   * @return how much it runs across, 1 for right, and up or down, -1 for up
   */
  public int[] drive(Direction facing) {
    return null;
  }

  /**
   * Returns how much faster the entity moves, as a share of its usual speed, added to every
   * other status's: 0.5 for half as fast again, -0.3 for 30% slower.
   */
  public double getSpeedBonus() {
    return 0;
  }

  /** Returns whether the entity cannot attack, use items or use skills. */
  public boolean preventsActing() {
    return false;
  }

  /** Returns whether attacks do nothing to the entity and stun whoever makes them. */
  public boolean parries() {
    return false;
  }

  /** Returns whether attacks do nothing to the entity. */
  public boolean preventsHarm() {
    return false;
  }

  /** Returns whether the entity blocks attacks, as behind a raised shield. */
  public boolean blocks() {
    return false;
  }

  /** Returns how much defense the status adds to the entity's own. */
  public int getDefenseBonus() {
    return 0;
  }

  /** Returns how much magic resist, in percent, the status adds to the entity's own. */
  public int getMagicResistBonus() {
    return 0;
  }

  /**
   * Returns the texture folder of the effect seen over the entity, which still looks as it does
   * otherwise; null for none. {@link game.interactor.gamemodel.scene.StatusEffects} says how
   * the effect's transparent images fit the entity.
   */
  public String getTexturePath() {
    return null;
  }
}
