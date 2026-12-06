package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Losing life to dark magic: one hp every {@link GameSettings#DRAIN_TICKS_PER_HP} ticks. */
public final class DrainState extends NegativeStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a drain.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public DrainState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public double getHpLossPerTick() {
    return 1.0 / GameSettings.DRAIN_TICKS_PER_HP;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/drain";
  }
}
