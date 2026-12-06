package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Being safe from every attack, with golden light streaming from the body. */
public final class InvincibleState extends PositiveStatus {
  private static final long serialVersionUID = 1L;

  /** Creates invincibility for {@link GameSettings#INVINCIBLE_TICKS} ticks. */
  public InvincibleState() {
    this(GameSettings.INVINCIBLE_TICKS);
  }

  /**
   * Creates invincibility.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public InvincibleState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean preventsHarm() {
    return true;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/invincible";
  }
}
