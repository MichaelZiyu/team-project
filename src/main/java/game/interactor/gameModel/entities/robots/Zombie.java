package game.interactor.gamemodel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.gamemodel.entities.EntityType;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.settings.GameSettings;

/**
 * A mob that follows the player it sees, jumping onto terraces in its way, and attacks them from
 * close by.
 */
public class Zombie extends Brawler {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a zombie.
   *
   * @param id its id
   * @param textureLoader loads its images
   */
  public Zombie(String id, LoadTextureBoundary textureLoader) {
    super(new EntityStats(
        GameSettings.ZOMBIE_HP,
        GameSettings.ZOMBIE_ATTACK,
        GameSettings.ZOMBIE_RUN_COEFFICIENT,
        GameSettings.ZOMBIE_WALKING_SPEED
    ), id, textureLoader);
  }

  @Override
  public EntityType getType() {
    return EntityType.ZOMBIE;
  }

  /** Groans now and then, on each computer for itself. */
  @Override
  public void tick() {
    super.tick();
    if (Math.random() * GameSettings.ZOMBIE_GROAN_TICKS < 1) {
      InteractiveSystem.play(Sound.ZOMBIE, this);
    }
  }

  @Override
  protected int getSightRange() {
    return GameSettings.ZOMBIE_SIGHT_RANGE;
  }

  @Override
  protected int getReach() {
    return GameSettings.ZOMBIE_ATTACK_RANGE;
  }

  @Override
  protected double getKnockback() {
    return GameSettings.ZOMBIE_KNOCKBACK;
  }

  @Override
  protected int getAttackCooldown() {
    return GameSettings.ZOMBIE_ATTACK_COOLDOWN;
  }

  @Override
  public int getWidth() {
    return GameSettings.ZOMBIE_WIDTH;
  }

  @Override
  public int getHeight() {
    return GameSettings.ZOMBIE_HEIGHT;
  }

  @Override
  public void loadTexture() {
    stateManager.loadTexture("textures/mobs/zombie", getWidth(), getHeight());
  }

  @Override
  protected int getBaseDefense() {
    return GameSettings.ZOMBIE_DEFENSE;
  }

  @Override
  protected int getBaseMagicResist() {
    return GameSettings.ZOMBIE_MAGIC_RESIST;
  }
}
