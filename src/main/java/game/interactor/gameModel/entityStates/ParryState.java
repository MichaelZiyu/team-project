package game.interactor.gamemodel.entitystates;

/**
 * Having just raised a shield: every attack is turned back on whoever makes it. Its dome's rim
 * flashes gold meanwhile.
 */
public final class ParryState extends PositiveStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a parry.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public ParryState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean parries() {
    return true;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/parry";
  }
}
