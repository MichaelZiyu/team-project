package game.interactor.gamemodel.entitystates;

/**
 * Harm that someone put on an entity, such as a stun or a burn: being purified takes it away, and
 * keeps it off.
 */
public abstract non-sealed class NegativeStatus extends StatusState {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the harm.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  protected NegativeStatus(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public final boolean isHarmful() {
    return true;
  }
}
