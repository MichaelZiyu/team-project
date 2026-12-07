package game.interactor.gamemodel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.gamemodel.entities.EntityType;
import game.settings.GameSettings;

/** A maggot out of a fission beast: small and quick, it crawls after a player and bites. */
public class Maggot extends Brawler {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a maggot.
   *
   * @param id its id
   * @param textureLoader loads its images
   */
  public Maggot(String id, LoadTextureBoundary textureLoader) {
    super(new EntityStats(
        GameSettings.MAGGOT_HP,
        GameSettings.MAGGOT_ATTACK,
        1,
        GameSettings.MAGGOT_WALKING_SPEED
    ), id, textureLoader);
  }

  @Override
  public EntityType getType() {
    return EntityType.MAGGOT;
  }

  @Override
  protected int getSightRange() {
    return GameSettings.MAGGOT_SIGHT_RANGE;
  }

  @Override
  protected int getReach() {
    return GameSettings.MAGGOT_ATTACK_RANGE;
  }

  @Override
  protected double getKnockback() {
    return 0;
  }

  @Override
  protected int getAttackCooldown() {
    return GameSettings.MAGGOT_ATTACK_COOLDOWN;
  }

  @Override
  protected Sound getAttackSound() {
    return Sound.MAGGOT_BITE;
  }

  /** It crawls without a sound. */
  @Override
  protected Sound getStepSound() {
    return null;
  }

  @Override
  public int getWidth() {
    return GameSettings.MAGGOT_WIDTH;
  }

  @Override
  public int getHeight() {
    return GameSettings.MAGGOT_HEIGHT;
  }

  @Override
  public void loadTexture() {
    stateManager.loadTexture("textures/mobs/maggot", getWidth(), getHeight());
  }

  @Override
  protected int getBaseDefense() {
    return GameSettings.MAGGOT_DEFENSE;
  }

  @Override
  protected int getBaseMagicResist() {
    return GameSettings.MAGGOT_MAGIC_RESIST;
  }
}
