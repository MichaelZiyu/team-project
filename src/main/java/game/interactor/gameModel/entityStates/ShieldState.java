package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Standing behind a raised shield, which takes some of the damage. */
public final class ShieldState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /** Creates the state for as long as a parry and a raised shield last together. */
  public ShieldState() {
    this(GameSettings.PARRY_TICKS + GameSettings.SHIELD_TICKS);
  }

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public ShieldState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean preventsMoving() {
    return true;
  }

  @Override
  public double getDamageShare() {
    return GameSettings.SHIELD_DAMAGE_SHARE;
  }
}
