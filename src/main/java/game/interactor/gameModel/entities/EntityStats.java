package game.interactor.gamemodel.entities;

import game.settings.GameSettings;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

/**
 * Data structure representing statistics of any entity such as hp, attack...
 */
public class EntityStats implements Serializable {
  private static final long serialVersionUID = 1L;

  private int maxHp;
  private int hp;
  private int attack;
  private double runCoefficient;
  private double walkingSpeed;

  /** Damage taken that does not add up to a whole hp yet, such as through a shield. */
  private double partialDamage;

  private int level;

  /** The experience gained since the last level. */
  private int exp;

  /**
   * Creates the statistics of an entity at full hp.
   *
   * @param hp its most hp
   * @param attack its attack
   * @param runCoefficient how much faster it runs than it walks
   * @param walkingSpeed how fast it walks, in pixels a tick
   */
  public EntityStats(int hp, int attack, double runCoefficient, double walkingSpeed) {
    this.maxHp = hp;
    this.hp = hp;
    this.attack = attack;
    this.runCoefficient = runCoefficient;
    this.walkingSpeed = walkingSpeed;
  }

  private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
    input.defaultReadObject();
    if (maxHp == 0) {
      // Saved before anyone could be hurt: the hp was always full.
      maxHp = hp;
    }
  }

  /** Takes away hp, down to 0. Fractions are kept until they add up to a whole hp. */
  public void takeDamage(double damage) {
    if (damage == Double.POSITIVE_INFINITY) { // Swallowed whole: nothing is left over.
      partialDamage = 0;
      setHp(0);
      return;
    }
    double total = partialDamage + damage;
    // Within a hair of a whole hp is a whole hp, so that sums such as five times 0.6, or
    // thirty times 1/30, add up as they should.
    int whole = (int) Math.floor(total + 1e-9);
    partialDamage = Math.max(0, total - whole);
    setHp(hp - whole);
  }

  /** Gives back hp, up to the maximum. */
  public void heal(int amount) {
    setHp(hp + amount);
  }

  /** Gives back all hp, and forgets any damage that had not added up to a whole hp. */
  public void restore() {
    hp = maxHp;
    partialDamage = 0;
  }

  /** Sets the hp, kept between 0 and the maximum. */
  public void setHp(int hp) {
    this.hp = Math.clamp(hp, 0, maxHp);
  }

  /**
   * Adds experience, which turns into a level each time there is enough.
   *
   * @return how many levels were gained
   */
  public int gainExp(int amount) {
    int total = exp + amount;
    int gained = total / GameSettings.MAX_EXP;
    setProgress(level + gained, total % GameSettings.MAX_EXP);
    return gained;
  }

  /**
   * Sets the level and the experience toward the next, which is kept within its range.
   *
   * @param level the level
   * @param exp the experience
   */
  public void setProgress(int level, int exp) {
    this.level = level;
    this.exp = Math.clamp(exp, 0, GameSettings.MAX_EXP);
  }

  public int getLevel() {
    return level;
  }

  public int getExp() {
    return exp;
  }

  public int getHp() {
    return hp;
  }

  public int getMaxHp() {
    return maxHp;
  }

  /** Returns how much hp one attack takes away. */
  public int getAttack() {
    return attack;
  }

  /** Returns how many times faster running is than walking. */
  public double getRunCoefficient() {
    return runCoefficient;
  }

  /** Returns the walking speed, in pixels per tick. */
  public double getWalkingSpeed() {
    return walkingSpeed;
  }
}
