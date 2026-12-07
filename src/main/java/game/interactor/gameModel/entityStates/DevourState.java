package game.interactor.gamemodel.entitystates;

/**
 * Being swallowed once it runs out, unless it ends before: on its last tick the entity loses all
 * its hp.
 */
public final class DevourState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long until the entity is swallowed, in ticks
   */
  public DevourState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public double getHpLossPerTick() {
    return getRemainingTicks() == 1 ? Double.POSITIVE_INFINITY : 0;
  }
}
