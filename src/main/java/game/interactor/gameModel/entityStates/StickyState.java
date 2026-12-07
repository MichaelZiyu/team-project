package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Wading through goo: the entity moves slower, and cannot jump out of it. */
public final class StickyState extends NegativeStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public StickyState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public double getSpeedBonus() {
    return -GameSettings.GOO_SLOWDOWN;
  }

  @Override
  public boolean preventsJumping() {
    return true;
  }
}
