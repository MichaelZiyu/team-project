package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Wading in water: the entity moves slower. */
public final class InWaterState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public InWaterState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public double getSpeedBonus() {
    return -GameSettings.IN_WATER_SLOWDOWN;
  }
}
