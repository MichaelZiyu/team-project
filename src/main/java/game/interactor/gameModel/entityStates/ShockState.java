package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Being shocked by an electromagnetic blast: sparks crackle over the body, and it moves slowly. */
public final class ShockState extends NegativeStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a shock.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public ShockState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public double getSpeedBonus() {
    return -GameSettings.SHOCK_SLOWDOWN;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/shock";
  }
}
