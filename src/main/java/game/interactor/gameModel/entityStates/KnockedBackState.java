package game.interactor.gamemodel.entitystates;

/**
 * Just knocked back: the entity cannot attack until it has its footing again. Every knockback
 * starts it afresh, so one knocked back again and again cannot attack at all. It is not seen.
 */
public final class KnockedBackState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public KnockedBackState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean preventsAttacking() {
    return true;
  }
}
