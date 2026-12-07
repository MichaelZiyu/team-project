package game.interactor.gamemodel.entitystates;

/**
 * Being swallowed: the entity is not seen at all, from the moment it goes down a throat until
 * it comes back to life.
 */
public final class SwallowedState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts at most, in ticks, unless revived first
   */
  public SwallowedState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean hidesBody() {
    return true;
  }

  @Override
  public boolean endsOnRevival() {
    return true;
  }
}
