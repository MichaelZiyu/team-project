package game.interactor.gamemodel.entitystates;

/** Breaking free of a grab, as everyone sees it: sand bursting off the entity. */
public final class BreakFreeState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it is seen, in ticks
   */
  public BreakFreeState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public String getTexturePath() {
    return "textures/status/breakfree";
  }
}
