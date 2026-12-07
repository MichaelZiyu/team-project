package game.interactor.gamemodel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.bullets.BulletType;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.inventorysystem.InventorySystem;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
import game.interactor.outputdata.commands.SummonCommand;
import java.awt.geom.Rectangle2D;

/**
 * A mob that attacks: it strikes, or shoots, and then waits a while before it may attack again.
 * Each kind decides how it attacks, and when, in {@link #act}.
 */
public abstract class HostileMob extends Mob {
  private static final long serialVersionUID = 1L;

  /** How many ticks are left until the mob may attack again. */
  private int cooldown;

  /**
   * Creates a mob that attacks.
   *
   * @param stats its statistics
   * @param id its id
   * @param textureLoader loads its images
   */
  protected HostileMob(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
    super(stats, id, textureLoader);
  }

  /** Returns how many ticks the mob waits between attacks. */
  protected abstract int getAttackCooldown();

  /** Returns how the mob attacks. */
  protected abstract Attack getAttack();

  /** Returns the sound of the mob's attack. */
  protected Sound getAttackSound() {
    return Sound.PUNCH;
  }

  @Override
  public void tick() {
    super.tick();
    if (cooldown > 0) {
      cooldown--;
    }
  }

  /**
   * Returns whether the mob has cooled down from its last attack, and no status, such as just
   * having been knocked back, keeps it from attacking.
   *
   * @return true if it may attack again
   */
  protected boolean canAttack() {
    return cooldown == 0 && !stateManager.isKeptFromAttacking();
  }

  /** Attacks the way the mob faces, if it can act. */
  protected void attack() {
    if (startAttack(InventorySystem.EMPTY_HANDS)) {
      makeSound(getAttackSound());
      strike();
      startCooldown();
    }
  }

  /** Does what the mob's attack does, without showing it. */
  protected final void strike() {
    strike(getAttack());
  }

  /** Does what an attack does, the way the mob faces, without showing it. */
  protected final void strike(Attack attack) {
    InteractiveSystem.broadcast(new Interaction(this, stateManager.getFacing(), attack));
  }

  /**
   * Shoots a bullet from the mob's middle at the middle of a target, as far as it is now: it
   * vanishes there if it touches no one on the way.
   *
   * @param bullet the kind of bullet
   * @param target whom it is aimed at
   * @param height how high up the mob it leaves from, as a share of its height
   */
  protected final void shoot(BulletType bullet, InteractiveEntity target, double height) {
    // Straight across the picture, from where the mob is drawn to where the target is.
    double fromX = getLocation()[0];
    double fromY = getLocation()[1] + getElevation() + getHeight() * height;
    Rectangle2D aim = target.getSeenBox();
    double right = aim.getCenterX() - fromX;
    double up = aim.getCenterY() - fromY;
    double distance = Math.max(Math.hypot(right, up), 1);
    // A kind that homes in goes after the target; the others fly straight there.
    InteractiveSystem.announce(new SummonCommand(bullet, getId(), fromX, fromY,
        right / distance, up / distance, distance, target.getId()));
  }

  /** Makes the mob wait before it may attack again. */
  protected final void startCooldown() {
    cooldown = getAttackCooldown();
  }
}
