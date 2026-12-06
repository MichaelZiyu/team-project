package game.interactor.gamemodel.entitystates;

/**
 * Being bound, as by a web: the entity cannot walk, jump or raise a shield, nor parry, but it can
 * still turn and attack.
 */
public final class BindState extends NegativeStatus {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a bind.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public BindState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean preventsMoving() {
    return true;
  }

  @Override
  public boolean preventsShielding() {
    return true;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/bind";
  }
}
