package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Being unable to do anything, with stars circling over the head. */
public final class StunState extends NegativeStatus {
  private static final long serialVersionUID = 1L;

  /** Creates a stun for {@link GameSettings#STUN_TICKS} ticks. */
  public StunState() {
    this(GameSettings.STUN_TICKS);
  }

  /**
   * Creates a stun.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public StunState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean preventsMoving() {
    return true;
  }

  @Override
  public boolean preventsActing() {
    return true;
  }

  @Override
  public String getTexturePath() {
    return "textures/status/stun";
  }
}
