package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/**
 * Behind a raised shield, seen as a dome round the whole body, which blocks attacks from every
 * side: the entity's defense and magic resist are higher while it lasts, and it walks at half
 * speed, and cannot run.
 */
public final class ShieldState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public ShieldState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public double getSpeedBonus() {
    return -GameSettings.SHIELD_SLOWDOWN;
  }

  @Override
  public boolean preventsRunning() {
    return true;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/shield";
  }

  @Override
  public boolean blocks() {
    return true;
  }

  @Override
  public int getDefenseBonus() {
    return GameSettings.SHIELD_DEFENSE_BONUS;
  }

  @Override
  public int getMagicResistBonus() {
    return GameSettings.SHIELD_MAGIC_RESIST_BONUS;
  }
}
