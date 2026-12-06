package game.interactor.gamemodel.entitystates;

/** A boon an entity has for a while, such as being invincible. Nothing takes it away early. */
public abstract non-sealed class PositiveStatus extends StatusState {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the boon.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  protected PositiveStatus(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public final boolean isHarmful() {
    return false;
  }
}
